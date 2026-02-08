package com.thorg.core.data.request

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.annotation.VisibleForTesting
import com.asgard.core.serialization.AsgardJson
import com.asgard.core.serialization.AsgardSerializable
import com.thorg.core.index.searchIndex.SearchRequestConverter
import com.thorg.core.orchestration.config.SearchBoostConfigOverride
import kotlinx.serialization.Serializable

/**
 * Search request that aligns with how data will look like coming from UI.
 *
 * This will be converted into lower level data structure by
 * [SearchRequestConverter]
 * */
@Serializable
data class SimpleSearchRequestUI(
  val searchString: String = "",
  val fuzzinessLevel: Int = 0,
  val maxResultCount: Int? = null,
  val updateDateFilter: DateFilter? = null,
  /**
   * Data for this filter comes from [Visit History](thorg://notes/8ibs0piy6rnlh33tewcgoby)
   * */
  val visitedDateFilter: DateFilter? = null,
  /**
   * Maps to [CommonRetrieveRequest.inSubtreeNameFilter](thorg://notes/seugcbwy1w89rxypnnhmblg)
   * */
  val inSubtreeNameFilter: String? = null,
  /**
   *  [visitedDateSortThreshold](thorg://notes/vlmnvb2tpg9shwalt2wvarg)
   *
   *  Primary use case for setting this in search request rather than from
   *  configuration is for integration tests. In default app behavior this
   *  is envisioned to be null in search request. */
  val visitedDateSortThreshold: Double? = null,
  /**
   * Optional boost overrides for this search request.
   *
   * When set, these values override the corresponding fields in [SearchBoostConfig]
   * for this request only. Primarily used by auto-completion to boost note name matches.
   */
  val searchBoostConfigOverride: SearchBoostConfigOverride? = null,
) : AsgardSerializable {
  /**
   * This should contain all the [DateFilter] of the search request. We add this level of
   * complexity instead of just comparing with non-null each field for 2 reasons:
   * 1) so that we can add a unit test that makes sure all the Date Filters are accounted for.
   * 2) so we don't have to modify the if statement logic. */
  @VisibleForTesting
  @Suppress("PropertyName")
  val _allDateFilters: List<DateFilter?>
    get() {
      val filters = mutableListOf<DateFilter?>()
      filters.add(updateDateFilter)
      filters.add(visitedDateFilter)
      return filters
    }

  override fun toJson(): String = AsgardJson.toJson(serializer(), this)

  /**
   * If any of the time filters are set this function should return true.
   *
   * Related: [time filtered search commands](thorg://notes/xew38kktb0w6b71bkxkxdk0)
   * */
  @AnchorPoint("anchor_point.iGBToqGE1Ud9IyYy93PfRFXy.E")
  fun isTimeFiltered(): Boolean = _allDateFilters.any { it != null }
}
