package com.thorg.serverInterface

/** Note: We need actual constants to be used in annotations (cannot use functions).
 *
 * @AnchorPoint("anchor_point.APukcw953CrJsXd0ppaL5vva.E")
 * */
class ThorgServerConstants {
  class UrlPath {
    class Dev {
      companion object {
        const val PATH = "/dev"
      }

      /**
       * This url path will be suffixed by the type of program you want to open the file in
       * refer to the controller that uses this path for the currently supported apps. */
      class OpenIn {
        companion object {
          const val PATH = "${com.thorg.serverInterface.ThorgServerConstants.UrlPath.Dev.Companion.PATH}/open-in"
        }
      }

      class DumpThorgState {
        companion object {
          const val PATH =
            "${com.thorg.serverInterface.ThorgServerConstants.UrlPath.Dev.Companion.PATH}/dump-thorg-state"
        }
      }

      class DevControllerFindFirstAnchorPointAndOpenIn {
        companion object {
          const val PATH =
            "${Dev.Companion.PATH}/find-first-anchor-point-and-open-in"
        }
      }

      class ThrowException {
        companion object {
          const val PATH = "${Dev.Companion.PATH}/throw-exception"
        }
      }

      class InspectScope {
        companion object {
          const val PATH = "${Dev.Companion.PATH}/inspect-scope"
        }
      }

      class BenchmarkTurnaround {
        companion object {
          const val PATH = "${Dev.Companion.PATH}/benchmark-turnaround"
        }
      }

      class SseTriggerTestEvent {
        companion object {
          const val PATH = "${Dev.Companion.PATH}/sse-trigger-test-event"
        }
      }
    }

    /** Note previews is a note that has markdown truncated. */
    object NotePreviews {
      const val PATH = "/note-previews"

      object Get {
        const val PATH = "${NotePreviews.PATH}/get"

        object Suffix {
          // TODO: rename from simple search to search
          const val BY_SEARCH = "/by-search"
          const val BY_LOOKUP = "/by-lookup"
          const val ALL = "/all"
        }
      }
    }

    class Notes {
      companion object {
        const val PATH = "/notes"
      }

      /**
       *
       * To be able to power opening links like:
       *
       * http://localhost:7567/notes/7gn1g8ucwngbi1o7t5322mz
       *
       * This will use GET request.
       * */
      class GetDendronWebviewLink {
        companion object {
          const val PATH = "/notes/"
        }
      }

      /** Note within [[GetDendronWebviewLink]] we also use the same prefix
       *  Hence, we should not be using /notes/<XX> with HTTP GET within these
       *  paths as [[GetDendronWebviewLink]] will already take that path.*/
      class Get {
        companion object {
          const val PATH = "${Notes.PATH}/get"
        }

        /** Suffix for notes/get */
        class Suffix {
          companion object {
            const val ALL = "/all"

            /** Matches ony those notes that have this exact name. */
            const val BY_EXACT_NAME = "/by-exact-name"
            const val BY_ID = "/by-id"
            const val CHILDREN_BY_EXACT_NAME = "/children/by-exact-name"
            const val DESCENDENTS_BY_EXACT_NAME = "/descendents/by-exact-name"
            const val DESCENDENTS_BY_ID = "/descendents/by-id"
            const val DESCENDENTS_WITH_EMBEDS_BY_ID = "/descendents-with-embeds/by-id"

            /** notes/get/by-path */
            const val BY_PATH = "/by-path"
          }
        }
      }

      class Id {
        companion object {
          const val PATH = "${Notes.PATH}/id"
        }

        /** Suffix for notes/id */
        class Suffix {
          companion object {
            const val ALL = "/all"
            const val BY_PATH = "/by-path"
            const val BY_PATH_OR_NULL = "/by-path-or-null"
          }
        }
      }
    }

    class Graph {
      companion object {
        /** Base path for all graph operations. Example: "/graph" */
        const val PATH = "/graph"
      }

      class Visualization {
        /** Suffixes for specific visualization actions, relative to Graph.PATH */
        class Suffix {
          companion object {
            /** Path suffix for visualization endpoint. Example: "/get-visualization" */
            const val GET_VISUALIZATION = "/get-visualization"
          }
        }
      }
    }

    class Admin {
      companion object {
        /** Base path for all admin operations. Example: "/admin" */
        const val PATH = "/admin"
      }

      /** Suffixes for specific admin actions, relative to Admin.PATH */
      class Suffix {
        companion object {
          /** Path suffix for server shutdown. Example: "/shutdown" */
          const val SHUTDOWN = "/shutdown"

          /** Path suffix for memory report. Example: "/memoryReport" */
          const val MEMORY_REPORT = "/memoryReport"
          // Future admin actions can be added here, e.g.:
          // const val RESTART = "/restart"
          // const val STATUS = "/status"
        }
      }
    }

    /** [Visit History](thorg://notes/8ibs0piy6rnlh33tewcgoby) */
    class VisitHistory {
      companion object {
        /** Base path for all visit history operations. Example: "/visit-history" */
        const val PATH = "/visit-history"
      }

      /** Suffixes for specific visit history actions, relative to VisitHistory.PATH */
      class Suffix {
        companion object {
          /** Path suffix for recording visit event. Example: "/record-event" */
          const val RECORD_EVENT_BY_NOTE_ID = "/record-event/by-note-id"
          const val ENQUEUE_EVENT_BY_PATH = "/enqueue-event/by-note-path"
        }
      }
    }

    /** New note operations */
    class NoteCreation {
      companion object {
        /** Base path for all new note operations. Example: "/note-creation" */
        const val PATH = "/note-creation"
      }

      /** Suffixes for specific new note actions, relative to NewNote.PATH */
      class Suffix {
        companion object {
          /** Path suffix for vault choices endpoint. Example: "/get-vault-choices" */
          const val VAULT_CHOICES = "/get-vault-choices"

          /** Path suffix for create note endpoint. Example: "/create-note" */
          const val CREATE_NOTE = "/create-note"
        }
      }
    }

    /** Vault registration and de-registration operations. */
    class Vault {
      companion object {
        /** Base path for all vault operations. Example: "/vault" */
        const val PATH = "/vault"
      }

      /** Suffixes for specific vault actions, relative to Vault.PATH */
      class Suffix {
        companion object {
          /** Path suffix for vault registration. Example: "/register" */
          const val REGISTER = "/register"

          /** Path suffix for vault de-registration. Example: "/deregister" */
          const val DEREGISTER = "/deregister"

          /** Path suffix for getting list of vaults for de-registration. Example: "/get-list-for-deregistration" */
          const val GET_LIST_FOR_DEREGISTRATION = "/get-list-for-deregistration"

          /** Path suffix for getting list of directories available for registration. Example: "/get-list-for-registration" */
          const val GET_LIST_FOR_REGISTRATION = "/get-list-for-registration"
        }
      }
    }

    /** Synchronization operations. */
    class Sync {
      companion object {
        /** Base path for all sync operations. Example: "/sync" */
        const val PATH = "/sync"
      }

      /** Suffixes for specific sync actions, relative to Sync.PATH */
      class Suffix {
        companion object {
          /** Path suffix for await settled endpoint. Example: "/await-settled" */
          const val AWAIT_SETTLED = "/await-settled"
        }
      }
    }

    /** Deep health checks for ThorgKernel infrastructure components. */
    class Health {
      companion object {
        /** Base path for all health operations. Example: "/health" */
        const val PATH = "/health"
      }

      /**
       * Deep health checks that exercise actual infrastructure
       * (file watchers, indexes, etc.) rather than simple "is it running" checks.
       */
      class Deep {
        companion object {
          /** Base path for deep health checks. Example: "/health/deep" */
          const val PATH = "${Health.PATH}/deep"
        }

        /** Suffixes for specific deep health check actions, relative to Health.Deep.PATH */
        class Suffix {
          companion object {
            /**
             * Path suffix for directory monitoring health check.
             * Example: "/directory-monitoring"
             *
             * Full path: "/health/deep/directory-monitoring"
             */
            const val DIRECTORY_MONITORING = "/directory-monitoring"
          }
        }
      }
    }
  }

  /** SSE endpoints for real-time event streaming. */
  object Sse {
    const val PATH_PREFIX = "/vsc/sse/per-view"

    /** Per-view SSE endpoints. */
    object PerView {
      /** SSE endpoint for the main Thorg webview (note tree, metadata panel). */
      const val THORG_MAIN_WEBVIEW = "$PATH_PREFIX/thorg-main-webview"

      /** SSE endpoint for the VSCode extension host. */
      const val THORG_EXT_HOST = "$PATH_PREFIX/thorg-ext-host"
    }
  }

  /** VSCode-specific API endpoints. */
  object VSC {
    const val PATH_PREFIX = "/vsc/api"

    /** Per-view specific endpoints. */
    object PerView {
      const val PATH = "$PATH_PREFIX/per-view"

      /** Active markdown editor synchronization endpoints. */
      object ActiveMarkdownEditor {
        const val PATH = "${PerView.PATH}/active-markdown-editor"

        /** Suffixes for specific markdown editor actions, relative to ActiveMarkdownEditor.PATH */
        object Suffix {
          /** Suffix for changes from the native VSCode text editor. */
          const val CHANGE_FROM_NATIVE = "/change-from-native"

          /** Suffix for changes from the WYSIWYG webview editor. */
          const val CHANGE_FROM_WEBVIEW = "/change-from-webview"

          /** Suffix for wiki-link auto-completion suggestions. */
          const val AUTO_COMPLETE = "/auto-complete"
        }
      }

      /** Wiki link resolution endpoints for WYSIWYG editor. */
      object WikiLinkResolver {
        const val PATH = "${PerView.PATH}/wiki-link-resolver"

        object Suffix {
          /** Suffix for metadata resolution. */
          const val METADATA = "/metadata"

          /** Suffix for transclusion content resolution. */
          const val TRANSCLUSION_CONTENT = "/transclusion-content"
        }
      }
    }
  }

  /** [Thorg Server Environment Variables](thorg://notes/h9fh51k3wux7ji9km5f42jg) */
  class EnvironmentVariables {
    companion object {
      /**
       * [MICRONAUT_SERVER_PORT](thorg://notes/bqn3771em4qbh2zln3o5se7)
       *
       *  [THORG_SERVER_PORT](thorg://notes/cxbqe89w1qqhiltr614uirh) is not
       *  actually respected by Micronaut server that is starting up so we should be
       *  using MICRONAUT_SERVER_PORT when figuring out which port we have started on.
       *  We use THORG_SERVER_PORT to set MICRONAUT_SERVER_PORT during start up.
       *  */
      const val ENV_KEY_THORG_SERVER_PORT = "MICRONAUT_SERVER_PORT"

      // TODO: CLENA UP

      /** [THORG_SERVER__SHOULD_OUT_PRINT_TO_CONSOLE](thorg://notes/eafxrtox2xjcxtfiogfqsd0) */
      @Deprecated(
        message =
          "This is deprecated as we are not using this environment variable anymore. " +
            "We are using the extra out options instead that are passed in through command line.",
      )
      const val SHOULD_OUT_PRINT_TO_CONSOLE = "THORG_SERVER__SHOULD_OUT_PRINT_TO_CONSOLE"
    }
  }
}
