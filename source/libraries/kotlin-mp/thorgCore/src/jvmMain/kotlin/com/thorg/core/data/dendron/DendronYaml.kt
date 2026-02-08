package com.thorg.core.data.dendron

import com.thorg.core.data.core.Vault

interface DendronYaml {
  /**
   * Gets the vaults that are stated within the dendron.yml file
   *
   * Does not perform parsing of the vault contents.
   *
   * For reviewer: We can consider making this return something like VaultInfo/VaultMetadata
   * instead of returning 'Vault' interface, that isn't ready to be used yet. However,
   * I presume we will want to make Vaults mutable objects and therefore for now
   * passing vaults that are do not yet have parsed notes. I can be very much influenced
   * here as it is a bit odd that we are getting the instances of vaults from a YAML file.
   *  */
  suspend fun getStatedVaults(): List<Vault>
}
