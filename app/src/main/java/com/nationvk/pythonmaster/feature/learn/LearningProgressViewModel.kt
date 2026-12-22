package com.nationvk.pythonmaster.feature.learn

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nationvk.pythonmaster.data.local.LessonProgressDao
import com.nationvk.pythonmaster.data.local.LessonProgressEntity
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class LearningProgressViewModel @Inject constructor(
    private val progressDao: LessonProgressDao
) : ViewModel() {
    val completedLessons = progressDao.observeAll().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList()
    )
    val completedCount = progressDao.observeCompletedCount().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), 0
    )

    fun markCompleted(lessonId: String, quizCorrect: Boolean) {
        viewModelScope.launch {
            progressDao.markCompleted(
                LessonProgressEntity(lessonId = lessonId, quizCorrect = quizCorrect)
            )
        }
    }
}
