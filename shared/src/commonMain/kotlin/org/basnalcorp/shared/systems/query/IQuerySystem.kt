package org.basnalcorp.shared.systems.query

interface IQuerySystem {
    suspend fun save(query: StandingQuery): QuerySaveResult
    suspend fun delete(name: String)
    fun listQueries(): List<StandingQuery>
    fun getQuery(name: String): StandingQuery?
    fun evaluate(name: String): QueryEvaluationResult
}
