//using Meadow.Models.Entities;

//namespace Meadow.Common.Mapping
//{
//    public static class UserMappingHelper
//    {
//        public static string GetFacultyName(User user)
//        {
//            if (user.StudyProgram == null) return "";

//            var fspByCity = user.StudyProgram.FacultyStudyPrograms
//                               .FirstOrDefault(f => f.Faculty?.City == user.City);

//            if (fspByCity != null)
//            {
//                return fspByCity.Faculty?.Name ?? "";
//            }

//            var fspFallback = user.StudyProgram.FacultyStudyPrograms.FirstOrDefault();
//            return fspFallback?.Faculty?.Name ?? "";
//        }

//        public static string GetUniversityName(User user)
//        {
//            if (user.StudyProgram == null) return "";
//            var fspByCity = user.StudyProgram.FacultyStudyPrograms
//                               .FirstOrDefault(f => f.Faculty?.City == user.City);

//            if (fspByCity != null)
//            {
//                return fspByCity.Faculty?.University?.Name ?? "";
//            }

//            var fspFallback = user.StudyProgram.FacultyStudyPrograms.FirstOrDefault();
//            return fspFallback?.Faculty?.University?.Name ?? "";
//        }
//    }
//}
