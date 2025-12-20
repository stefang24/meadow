using Mapster;
using Meadow.Models.DTOs;
using Meadow.Models.Entities;

namespace Meadow.Common.Mapping
{
    public class MapsterConfig : IRegister
    {
        public void Register(TypeAdapterConfig config)
        {
            config.NewConfig<User, UserSearchResponseDto>()
               .Map(dest => dest.StudyProgramName,
                   src => src.FacultyStudyProgram != null ? src.FacultyStudyProgram.StudyProgram.Name : "")
               .Map(dest => dest.FacultyName,
                   src => src.FacultyStudyProgram != null ? src.FacultyStudyProgram.Faculty.Name : "")
               .Map(dest => dest.UniversityName,
                   src => src.FacultyStudyProgram != null ? src.FacultyStudyProgram.Faculty.University.Name : "")
               .Map(dest => dest.Interests,
                   src => src.UserInterests != null
                       ? src.UserInterests.Select(ui => new InterestLookupDto
                       {
                           Id = ui.Interest.Id,
                           Name = ui.Interest.Name,
                           Category = ui.Interest.Category
                       }).ToList()
                       : new List<InterestLookupDto>());
        }
    }
}
