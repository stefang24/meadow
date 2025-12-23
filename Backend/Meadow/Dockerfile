# Build stage
FROM mcr.microsoft.com/dotnet/sdk:8.0 AS build
WORKDIR /src

# Copy csproj and restore dependencies
COPY ["Meadow.csproj", "./"]
RUN dotnet restore "Meadow.csproj"

# Copy everything else and build
COPY . .
RUN dotnet build "Meadow.csproj" -c Release -o /app/build

# Publish stage
FROM build AS publish
RUN dotnet publish "Meadow.csproj" -c Release -o /app/publish /p:UseAppHost=false

# Runtime stage
FROM mcr.microsoft.com/dotnet/aspnet:8.0 AS final
WORKDIR /app
EXPOSE 80

# Copy published files
COPY --from=publish /app/publish .

# Entry point
ENTRYPOINT ["dotnet", "Meadow.dll"]
