package com.example.satfinderpro.ui.history

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.example.satfinderpro.data.AlignmentHistory
import com.example.satfinderpro.data.AppDatabase
import kotlinx.coroutines.launch

class HistoryViewModel(application: Application) : AndroidViewModel(application) {
    private val historyDao = AppDatabase.getDatabase(application).historyDao()

    private val _historyList = MutableLiveData<List<AlignmentHistory>>()
    val historyList: LiveData<List<AlignmentHistory>> = _historyList

    fun loadHistory() {
        viewModelScope.launch {
            _historyList.postValue(historyDao.getAllHistory())
        }
    }

    fun deleteHistory(history: AlignmentHistory) {
        viewModelScope.launch {
            historyDao.delete(history)
            loadHistory()
        }
    }
}
