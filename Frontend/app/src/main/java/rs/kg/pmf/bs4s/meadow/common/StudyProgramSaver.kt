package rs.kg.pmf.bs4s.meadow.common

import android.os.Bundle
import androidx.compose.runtime.saveable.Saver
import androidx.core.os.bundleOf
import rs.kg.pmf.bs4s.meadow.models.StudyProgram

val StudyProgramSaver = Saver<StudyProgram?, Bundle>(

    save = { program ->
        if (program == null) {
            null
        } else {
            bundleOf(
                "id" to program.id,
                "name" to program.name
            )
        }
    },

    restore = { bundle ->
        if (bundle.containsKey("id")) {
            StudyProgram(
                id = bundle.getLong("id"),
                name = bundle.getString("name") ?: "",
                facultyStudyPrograms = emptyList()
            )
        } else {
            null
        }
    }
)