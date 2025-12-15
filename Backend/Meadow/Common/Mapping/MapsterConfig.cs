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
               .Map(dest => dest.StudyProgramName, src => src.StudyProgram.Name)
               .Map(dest => dest.FacultyName,
                   src => UserMappingHelper.GetFacultyName(src))
               .Map(dest => dest.UniversityName,
                   src => UserMappingHelper.GetUniversityName(src))
               .Map(dest => dest.Interests,
                   src => src.UserInterests.Select(ui => new InterestLookupDto
                   {
                       Id = ui.Interest.Id,
                       Name = ui.Interest.Name,
                       Category = ui.Interest.Category
                   }).ToList());
        }
    }
}
