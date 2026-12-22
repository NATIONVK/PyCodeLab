package com.nationvk.pythonmaster.feature.practice

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nationvk.pythonmaster.data.local.QuizAttemptDao
import com.nationvk.pythonmaster.data.local.QuizAttemptEntity
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class PracticeViewModel @Inject constructor(
    private val quizAttemptDao: QuizAttemptDao
) : ViewModel() {
    val recentAttempts = quizAttemptDao.observeRecent().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList()
    )
    val attemptCount = quizAttemptDao.observeAttemptCount().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), 0
    )
    val correctCount = quizAttemptDao.observeCorrectCount().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), 0
    )

    fun submit(lessonId: String, selectedIndex: Int, correctIndex: Int) {
        viewModelScope.launch {
            quizAttemptDao.insert(
                QuizAttemptEntity(
                    lessonId = lessonId,
                    selectedIndex = selectedIndex,
                    correctIndex = correctIndex,
                    isCorrect = selectedIndex == correctIndex
                )
            )
        }
    }
}
