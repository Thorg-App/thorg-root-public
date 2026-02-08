package com.thorg.core.data.impl

import com.thorg.core.data.NoteCompositeByNameFiltered

/**
 * Note bundle that has abstraction to better deal with displaying
 * data in tree view format.
 * */
interface TreeBundle {
  /**
   *  Top most root notes of this bundle, called the top ancestors.
   *
   *  In the following example of notes:
   *  ```
   *  a1.a2.a3-1
   *  A1.a2.a3-1
   *  b1.b2
   *  ```
   *  The [[topAncestors]] would be the following two composites: {[ a1, A1 ]},{[ b1 ]}
   *
   *  We aren't using root note vocabulary as Dendron uses 'root.md' to mean something else.
   *  Hence, aiming to avoid confusion on naming.
   *  */
  fun topAncestors(): List<NoteCompositeByNameFiltered>

  fun allNonEmptyInTree(): Set<NoteCompositeByNameFiltered>
}
