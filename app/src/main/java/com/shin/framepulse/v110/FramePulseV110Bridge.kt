package com.shin.framepulse.v110

import android.content.Context
import com.shin.framepulse.benchmark.BenchmarkComparison
import com.shin.framepulse.benchmark.BenchmarkHistoryStore
import com.shin.framepulse.benchmark.BenchmarkSessionRecord

class FramePulseV110Bridge(context: Context) {

    private val historyStore = BenchmarkHistoryStore(context)

    fun recentSessions(): List<BenchmarkSessionRecord> = historyStore.loadSessions()

    fun latestComparison(): BenchmarkComparison? = historyStore.compareWithPrevious(null)

    fun clearSessionHistory() = historyStore.clearHistory()
}
