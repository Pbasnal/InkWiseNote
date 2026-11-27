package org.basnalcorp.shared.systems.search

interface ISearchSystem {
    fun search(rawQuery: String): SearchQueryResult
}
