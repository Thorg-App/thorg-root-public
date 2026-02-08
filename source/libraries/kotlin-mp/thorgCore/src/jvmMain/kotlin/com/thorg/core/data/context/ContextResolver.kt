package com.thorg.core.data.context

import com.asgard.core.data.value.MessageWithValues
import com.asgard.core.data.value.Val
import com.asgard.core.exception.base.usercaused.AsgardUserCausedException
import com.asgard.core.file.file
import com.asgard.core.out.OutFactory
import com.asgard.core.serialization.yaml.InternalYamlList
import com.asgard.core.serialization.yaml.InternalYamlLiteral
import com.thorg.core.data.context.data.Context
import com.thorg.core.data.context.data.ContextFile
import com.thorg.core.data.core.Note
import com.thorg.core.extensions.from

/** Resolves [Context] for [Note] */
interface ContextResolver {
  fun resolve(note: Note): Context

  companion object {
    fun standard(outFactory: OutFactory): ContextResolver = ContextResolverImpl(outFactory)
  }
}

private class ContextResolverImpl(
  outFactory: OutFactory,
) : ContextResolver {
  override fun resolve(note: Note): Context {
    val optionalContext = note.frontMatter.data.value[InternalYamlLiteral("context")]

    if (optionalContext == null) {
      return Context.EMPTY
    } else {
      if (optionalContext !is InternalYamlList) {
        throw AsgardUserCausedException(
          MessageWithValues(
            "'context' field in frontmatter is expected to be a of type list; Got 'context' field with type=[${optionalContext::class}]",
            Val.from(note),
          ),
        )
      }

      val contextFiles =
        optionalContext.value.map { yamlContextLine ->
          ContextFile(file((yamlContextLine as InternalYamlLiteral).value))
        }

      return Context(
        type = Context.Type.SELF_ONLY,
        items = contextFiles,
      )
    }
  }
}
