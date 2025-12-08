using MapsterMapper;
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
            .OrderBy(f => f.Name)
            .ToList();
    }

    public async Task<List<InterestLookupDto>> GetInterestsAsync()
    {
        var interests = await _interestRepository.GetAllAsync();

        return _mapper.Map<List<InterestLookupDto>>(interests)
            .OrderBy(i => i.Category)
            .ThenBy(i => i.Name)
            .ToList();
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
        return new List<string> { "Musko", "Zensko" };
    }

    public List<string> GetStudyLevels()
    {
        return new List<string>
        {
            "OAS1", "OAS2", "OAS3", "OAS4", "OAS5", "OAS6",
            "MAS1", "MAS2",
            "DAS1", "DAS2", "DAS3"
        };
    }
}