package com.watchwise.app.data.catalog

import com.watchwise.app.core.model.CatalogFilters
import com.watchwise.app.core.model.Episode
import com.watchwise.app.core.model.FeedSection
import com.watchwise.app.core.model.MediaType
import com.watchwise.app.core.model.Person
import com.watchwise.app.core.model.Provider
import com.watchwise.app.core.model.Title
import com.watchwise.app.core.model.TitleDetails
import com.watchwise.app.core.model.TitlePage

/**
 * Source of movie and series data. [TmdbCatalogRepository] uses the TMDB API;
 * [DemoCatalogRepository] uses invented sample content when no API key is set.
 * Errors are thrown, never replaced with made-up results.
 */
interface CatalogRepository {
    val isDemo: Boolean

    /** Sections this source can genuinely provide (e.g. short dramas are demo-only). */
    val supportedSections: List<FeedSection>

    suspend fun section(section: FeedSection): List<Title>
    suspend fun details(type: MediaType, id: Long): TitleDetails
    suspend fun episodes(tvId: Long, season: Int): List<Episode>
    suspend fun search(query: String, filters: CatalogFilters, page: Int): TitlePage
    suspend fun discover(filters: CatalogFilters, page: Int): TitlePage
    suspend fun searchPeople(query: String): List<Person>
    suspend fun popularActors(): List<Person>
    suspend fun popularDirectors(): List<Person>
    suspend fun providers(): List<Provider>

    /** Recognisable titles for the onboarding grids. */
    suspend fun onboardingTitles(): List<Title>
}
