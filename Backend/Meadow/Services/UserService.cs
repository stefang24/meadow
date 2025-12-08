using MapsterMapper;
using Meadow.Models.DTOs;
using Meadow.Models.Entities;
using Meadow.Repositories;

namespace Meadow.Services
{
    public class UserService
    {

        private readonly UserRepository _repository;
        private readonly IMapper _mapper;

        public UserService(UserRepository repository, IMapper mapper) 
        {
            _repository = repository;
            _mapper = mapper;
        }
        public async Task<List<User>> GetAllUsersAsync()
        {
            return await _repository.GetAllUsersAsync();
        }

        public async Task<User?> GetUserByIdAsync(long id)
        {
            return await _repository.GetUserByIdAsync(id);
        }

        public async Task<PaginationResponse<UserSearchResponseDto>> SearchUsersAsync(UserSearchRequestDto searchDto) 
        {
            var (users, totalCount) = await _repository.SearchUsersAsync(searchDto);
            var userDtos = _mapper.Map<List<UserSearchResponseDto>>(users);

            var response = new PaginationResponse<UserSearchResponseDto>
            (
                items: userDtos,
                count: totalCount,
                pageNumber: searchDto.PageNumber,
                pageSize: searchDto.PageSize
            );

            return response;
        }
    }
}