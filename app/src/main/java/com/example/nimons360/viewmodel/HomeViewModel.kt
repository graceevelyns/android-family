//package com.example.nimons360.viewmodel
//
//import androidx.lifecycle.ViewModel
//import com.example.nimons360.data.api.dto.Family
//import dagger.hilt.android.lifecycle.HiltViewModel
//import kotlinx.coroutines.flow.MutableStateFlow
//import kotlinx.coroutines.flow.StateFlow
//import kotlinx.coroutines.flow.asStateFlow
//import javax.inject.Inject
//
//@HiltViewModel
//class HomeViewModel @Inject constructor() : ViewModel() {
//
//    private val _familiesState = MutableStateFlow<List<Family>>(emptyList())
//    val familiesState: StateFlow<List<Family>> = _familiesState.asStateFlow()
//
//    fun fetchFamilies() {
//        // TODO: Fetch families from repository and update familiesState.
//    }
//}
