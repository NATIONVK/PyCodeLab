package com.nationvk.pythonmaster.di

import com.nationvk.pythonmaster.data.execution.ChaquopyPythonExecutor
import com.nationvk.pythonmaster.domain.execution.PythonExecutor
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class PythonRuntimeModule {
    @Binds
    @Singleton
    abstract fun bindPythonExecutor(
        implementation: ChaquopyPythonExecutor
    ): PythonExecutor
}
