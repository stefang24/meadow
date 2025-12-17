using MapsterMapper;
using Meadow.Common.Constants;
using Meadow.Context;
using Meadow.Models.DTOs;
using Meadow.Repositories;
using Microsoft.EntityFrameworkCore;
namespace Meadow.Services;

public class LookupService : ILookupService
{
    private readonly IUniversityRepository _universityRepository;
    private readonly IFacultyRepository _facultyRepository;
    private readonly IInterestRepository _interestRepository;
    private readonly MeadowDbContext _context;
    private readonly IMapper _mapper;

    public LookupService(
        IUniversityRepository universityRepository,
        IFacultyRepository facultyRepository,
        IInterestRepository interestRepository,
        MeadowDbContext context,
        IMapper mapper)
    {
        _universityRepository = universityRepository;
        _facultyRepository = facultyRepository;
        _interestRepository = interestRepository;
        _context = context;
        _mapper = mapper;
    }

    public async Task<List<LookupDto>> GetUniversitiesAsync()
    {
        var universities = await _universityRepository.GetAllAsync();

        return _mapper.Map<List<LookupDto>>(universities)
            .OrderBy(u => u.Name)
            .ToList();
    }

    public async Task<List<LookupDto>> GetFacultiesAsync()
    {
        var faculties = await _facultyRepository.GetAllAsync();

        return _mapper.Map<List<LookupDto>>(faculties)
            .GroupBy(f => f.Name)
            .Select(g => g.First())
            .OrderBy(f => f.Name)
            .ToList();
    }

    public async Task<PaginationResponse<InterestLookupDto>> GetInterestsAsync(InterestSearchRequestDto request)
    {
        var (interests, totalCount) = await _interestRepository.SearchInterestsAsync(request);
        var interestDtos = _mapper.Map<List<InterestLookupDto>>(interests);

        return new PaginationResponse<InterestLookupDto>(
            items: interestDtos,
            count: totalCount,
            pageNumber: request.PageNumber,
            pageSize: request.PageSize
        );
    }

    public async Task<List<string>> GetCitiesAsync()
    {
        return await _context.Users
            .Select(u => u.City)
            .Distinct()
            .OrderBy(c => c)
            .ToListAsync();
    }

    public List<string> GetGenders()
    {
        return AppConstants.Genders;
    }

    public List<string> GetStudyLevels()
    {
        return AppConstants.StudyLevels;
    }
}