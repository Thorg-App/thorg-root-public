package com.thorg.core.kernel.internalApi

import com.asgard.core.annotation.AnchorPoint
import com.thorg.core.kernel.internalApi.vsc.VSCInternalAPI

/**
 * [KernelInternalApi](thorg://notes/22xdoi63dekdildphijk1n3)
 *
 * This is meant to be a higher level abstraction used by server controllers.
 *
 * This abstraction will live as part of the kernel and will expose
 * actions on the kernel.
 *
 * This API should be designed to be ready to expect input from the client,
 * and perform light massaging to get the input ready to be used by logic
 * holding classes. For example for create note:
 * Mutator has this method [com.thorg.core.mutate.NoteMutator.createNewNote],
 * but the method requires [Vault]. However,
 * from the client we aren't going to have an object max what we can have is the
 * path to the vault. Hence, this API will be responsible for massaging vault path
 * to actual vault object prior to passing it to logic holding mutator object.
 *
 * Also, at the time of this creation most of the server controllers do NOT use this
 * yet. But as time goes one we should migrate any logic from controller that reaches
 * directly into logical objects to use this layer of the API instead. And in the future
 * the controllers should become a very thin layer that massages data from external
 * API request/responses to internal API calls and vice versa.
 * */
@AnchorPoint("anchor_point.6KruHirvGKdUiaRAgdC6q2DK.E")
interface KernelInternalAPI {
  val note: NoteInternalAPI

  val vault: VaultInternalAPI

  val sync: SyncInternalAPI

  val vsc: VSCInternalAPI
}

