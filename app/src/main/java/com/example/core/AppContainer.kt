package com.example.core

import android.content.Context
import com.example.data.local.AppDatabase
import com.example.data.remote.NetworkModule
import com.example.data.repository.AiTourismRepository
import com.example.data.repository.TourismRepository

class AppContainer(context: Context) {
    private val database: AppDatabase = AppDatabase.getInstance(context)

    val tourismRepository: TourismRepository = TourismRepository(
        dao = database.tourismDao(),
        openMeteoService = NetworkModule.openMeteoService,
        nominatimService = NetworkModule.nominatimService,
        osrmService = NetworkModule.osrmService,
        wikipediaService = NetworkModule.wikipediaService
    )

    val aiTourismRepository: AiTourismRepository = AiTourismRepository()
}
