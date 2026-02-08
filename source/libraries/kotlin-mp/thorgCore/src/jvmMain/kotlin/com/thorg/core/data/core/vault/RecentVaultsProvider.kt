package com.thorg.core.data.core.vault

import com.thorg.core.data.core.Vault

/**
 * Provides vaults sorted by recent usage based on note visit history.
 */
interface RecentVaultsProvider {
  /**
   * Returns vaults ordered by recent usage, with vaults not in recent history appended alphabetically.
   *
   * "Imperfectly" because this uses a sample of recent notes to determine vault recency,
   * rather than analyzing the entire visit history. This provides good performance while still
   * capturing the most relevant recent vaults.
   *
   * If the recent notes don't cover all vaults, remaining vaults are appended in alphabetical order.
   *
   * Example: If the last 150 notes were in vault1 and vault2, but the user also has vault3 and vault4,
   * the result would be: [vault1, vault2, vault3, vault4] where vault3 and vault4 are sorted alphabetically.
   *
   * FILTERS: to registered vaults only.
   */
  suspend fun getRecentlyUsedVaultsImperfectly(): List<Vault>
}
