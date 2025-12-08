using Polly;
using Polly.CircuitBreaker;
using Polly.Retry;
using Polly.Timeout;
using System.Text;

namespace Meadow.Common.ExternalHttpClient
{
    public class ExternalHttpClient
    {
        private static readonly HttpClient _httpClient = new HttpClient();

        // Timeout policy: Fail if Python doesn't respond within 5 seconds
        private static readonly AsyncTimeoutPolicy<HttpResponseMessage> _timeoutPolicy =
            Policy.TimeoutAsync<HttpResponseMessage>(
                TimeSpan.FromSeconds(5),
                TimeoutStrategy.Pessimistic,
                onTimeoutAsync: (context, timespan, task, exception) =>
                {
                    Console.WriteLine($"[Timeout] Request exceeded {timespan.TotalSeconds}s.");
                    return Task.CompletedTask;
                });

        // Retry policy: retry 3 times with exponential backoff
        private static readonly AsyncRetryPolicy<HttpResponseMessage> _retryPolicy = Policy<HttpResponseMessage>
            .Handle<HttpRequestException>()
            .Or<TaskCanceledException>()
            .Or<TimeoutRejectedException>()
            .WaitAndRetryAsync(
                3,
                attempt => TimeSpan.FromMilliseconds(500 * attempt),
                (outcome, timespan, attempt, context) =>
                {
                    Console.WriteLine($"[Retry] Attempt {attempt} after {timespan.TotalMilliseconds}ms due to {outcome.Exception?.Message}");
                });

        // Circuit breaker: breaks after 2 consecutive failures, resets after 10 seconds
        private static readonly AsyncCircuitBreakerPolicy<HttpResponseMessage> _circuitBreakerPolicy = Policy<HttpResponseMessage>
            .Handle<HttpRequestException>()
            .Or<TaskCanceledException>()
            .CircuitBreakerAsync(
                handledEventsAllowedBeforeBreaking: 2,
                durationOfBreak: TimeSpan.FromSeconds(5),
                onBreak: (outcome, breakDelay) =>
                {
                    Console.WriteLine($"[CircuitBreaker] Opened for {breakDelay.TotalSeconds}s due to {outcome.Exception?.Message}");
                },
                onReset: () => Console.WriteLine("[CircuitBreaker] Reset, ready to send requests again."),
                onHalfOpen: () => Console.WriteLine("[CircuitBreaker] Half-open, testing next request...")
            );


        private static readonly IAsyncPolicy<HttpResponseMessage> _resiliencePolicy = _timeoutPolicy.WrapAsync(_retryPolicy).WrapAsync(_circuitBreakerPolicy);



        public static Task<HttpResponseMessage?> SendAsync(HttpMethod method, string url)
        {
            return SendRequestAsync(() => new HttpRequestMessage(method, url));
        }

        public static Task<HttpResponseMessage?> SendAsync(HttpMethod method, string url, Dictionary<string, string> headers)
        {
            return SendRequestAsync(() =>
            {
                var request = new HttpRequestMessage(method, url);
                foreach (var header in headers)
                    request.Headers.TryAddWithoutValidation(header.Key, header.Value);
                return request;
            });
        }

        public static Task<HttpResponseMessage?> SendAsync(HttpMethod method, string url, string body, string contentType)
        {
            return SendRequestAsync(() => new HttpRequestMessage(method, url)
            {
                Content = new StringContent(body, Encoding.UTF8, contentType)
            });
        }

        public static Task<HttpResponseMessage?> SendAsync(HttpMethod method, string url, string body, Dictionary<string, string> headers, string contentType)
        {
            return SendRequestAsync(() =>
            {
                var request = new HttpRequestMessage(method, url)
                {
                    Content = new StringContent(body, Encoding.UTF8, contentType)
                };

                foreach (var header in headers)
                    request.Headers.TryAddWithoutValidation(header.Key, header.Value);

                return request;
            });
        }

        private static async Task<HttpResponseMessage?> SendRequestAsync(Func<HttpRequestMessage> requestFactory)
        {
            try
            {
                var response = await _resiliencePolicy.ExecuteAsync(() =>
                {
                    var request = requestFactory();
                    return _httpClient.SendAsync(request);
                });
                return response;
            }
            catch (BrokenCircuitException ex)
            {
                Console.WriteLine($"[CircuitBreaker] Request blocked due to open circuit: {ex.Message}");
            }
            catch (Exception ex)
            {
                Console.WriteLine($"[Exception] Unexpected error: {ex.Message}");
            }

            return null;
        }
    }
}