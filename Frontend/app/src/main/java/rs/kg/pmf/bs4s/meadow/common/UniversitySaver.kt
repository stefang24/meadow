package rs.kg.pmf.bs4s.meadow.common

import android.os.Bundle
import androidx.core.os.bundleOf
import rs.kg.pmf.bs4s.meadow.models.University
import androidx.compose.runtime.saveable.Saver

val UniversitySaver = Saver<University?, Bundle>(
    save = { university ->
        bundleOf(
            "id" to university?.id,
            "name" to university?.name,
            "city" to university?.city,
        )
    },
    restore = { bundle ->
        University(
            id = bundle.getLong("id"),
            name = bundle.getString("name") ?: "",
            city = bundle.getString("city") ?: "",
            faculties = emptyList()
        )
    }
)