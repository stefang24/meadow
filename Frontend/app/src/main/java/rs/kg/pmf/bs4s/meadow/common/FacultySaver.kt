package rs.kg.pmf.bs4s.meadow.common

import android.os.Bundle
import androidx.compose.runtime.saveable.Saver
import androidx.core.os.bundleOf
import rs.kg.pmf.bs4s.meadow.models.Faculty

val FacultySaver = Saver<Faculty?, Bundle>(
    save = { faculty ->
        if (faculty == null) {
            null
        } else {
            bundleOf(
                "id" to faculty.id,
                "name" to faculty.name,
                "city" to faculty.city,
                "universityId" to faculty.universityId

            )
        }
    },

    restore = { bundle ->
        if (bundle.containsKey("id")) {
            Faculty(
                id = bundle.getLong("id"),
                name = bundle.getString("name") ?: "",
                city = bundle.getString("city") ?: "",
                universityId = bundle.getLong("universityId"),
                university = null,
                facultyStudyPrograms = emptyList()
            )
        } else {
            null
        }
    }
)