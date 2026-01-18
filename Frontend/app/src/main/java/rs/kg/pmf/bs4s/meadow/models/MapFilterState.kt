package rs.kg.pmf.bs4s.meadow.models

data class MapFilterState(
    val cities: Set<String> = emptySet(),
    val genders: Set<String> = emptySet(),
    val studyLevels: Set<String> = emptySet(),
    val universityIds: Set<Long> = emptySet(),
    val facultyIds: Set<Long> = emptySet(),
    val interestIds: Set<Long> = emptySet(),
    val maxDistance: Double = 1000.0
) {
    fun isActive(): Boolean {
        return cities.isNotEmpty() ||
                genders.isNotEmpty() ||
                studyLevels.isNotEmpty() ||
                universityIds.isNotEmpty() ||
                facultyIds.isNotEmpty() ||
                interestIds.isNotEmpty() ||
                maxDistance < 1000.0
    }

    fun reset(): MapFilterState = MapFilterState()

    private fun <T> Set<T>.toggle(item: T): Set<T> {
        return if (contains(item)) this - item else this + item
    }

    fun toggleCity(city: String) = copy(cities = cities.toggle(city))
    fun toggleGender(gender: String) = copy(genders = genders.toggle(gender))
    fun toggleStudyLevel(level: String) = copy(studyLevels = studyLevels.toggle(level))
    fun toggleUniversity(id: Long) = copy(universityIds = universityIds.toggle(id))
    fun toggleFaculty(id: Long) = copy(facultyIds = facultyIds.toggle(id))
    fun toggleInterest(id: Long) = copy(interestIds = interestIds.toggle(id))
    fun updateMaxDistance(distance: Double) = copy(maxDistance = distance)
}