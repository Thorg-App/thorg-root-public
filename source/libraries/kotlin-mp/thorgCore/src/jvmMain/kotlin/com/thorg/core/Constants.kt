package com.thorg.core

import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

class Constants {
  object Kernel {
    /**
     * By default, we will wait for initialization to complete when starting the kernel.
     *
     * The default value for initialization is set to TRUE mainly stemming from the thought
     * of "easy things should be easy and hard things possible". And making our APIs as
     * easy to use out of the box.
     *
     * By waiting for initialization to complete we aim to account for race conditions that
     * can make our testing harder to be reliable. While having this as argument will retain
     * our ability have partial functionality be available to the user during initialization. */
    const val DEFAULT_WAIT_FOR_INITIALIZATION = true
  }

  object ID {
    /** This length is supposed to have less chance of collision than UUID */
    val ALPHA_NUMERIC_ID_DEFAULT_LENGTH = 25

    val ALPHA_NUMERIC_CHARS: List<Char> = ('a'..'z') + ('0'..'9')
  }

  /**
   * Refer to [com.thorg.core.visitHistory.VisitationHistoryConfig]
   * for key configuration attributes. */
  object VisitHistory {
    const val DELAY_ON_WRITE_RETRY_MILLIS = 100L

    /** [In Close Vicinity](thorg://notes/2lzhwkj35xslcrs25ndbefb) */
    const val CLOSE_VICINITY_MILLIS = 2500L

    /** Let's say we throttle visit events sent from client at 1 second.
     *
     *  So let's say a customer is in note at for 2 hours without
     *  leaving the note at all and without unfocusing from the note
     *  (highly unlikely) that means 3600 events per hour or 7200 events per two hours.
     *
     *  We will start warning after this is breached. */
    const val MAX_SIZE_OF_IN_MEMORY_VISIT_HISTORY_BUFFER = 7200

    val CLOSE_TIMEOUT_DURATION_UNCHIPPED = 5.seconds

    /**
     * Keeping this tight: so that we don't have overlap in
     * FOCUS/UNFOCUS stretches. Also assigning it a special number so that
     * that it could stand out a bit.
     * */
    const val SELF_HEAL_POST_SIGKILL_MILLIS_TO_UNFOCUS = 107

    val RESOLVED_SEQUENCE_PROCESSOR_CADENCE = 50.milliseconds
  }

  object Markdown {
    val TAG_NOTES_NAME_PREFIX = "tags."
  }

  class EnvironmentVariables {
    companion object {
      const val THORG_ROOT = "THORG_ROOT"
    }
  }

  object Timeout {
    object ShallowParse {
      val TIMEOUT_TOTAL = 15.seconds
    }

    object MarkdownParse {
      /**
       * This is the timeout value in millis that gets multiplied per note.
       * There is also a minimum value that comes from configuration that
       * gets applied regardless of notes.
       *
       * Related note: [Markdown parsing Benchmark](thorg://notes/kj5up9m730ho9u0lneduq0u) */
      val TIMEOUT_PER_NOTE_MILLIS = 5
    }

    /** [Visit History](thorg://notes/8ibs0piy6rnlh33tewcgoby) */
    object VisitHistory {
      val TIMEOUT_FOR_WRITES_TO_COMPLETE = 1.seconds

      /** Timeout for visit writes to complete from the channel on close. */
      val TIMEOUT_FOR_WRITES_TO_COMPLETE_ON_CLOSE = 300.milliseconds
    }

    object Shutdown {
      val EVENT_SYSTEM_PROCESSING_ON_SHUTDOWN = 1000.milliseconds
      val LOGGING_FLUSH = 1000.milliseconds
    }

    object EnsureNoteIndexed {
      /**
       * Timeout for ensuring a note is indexed via file notification event processing.
       * This accounts for file reading, shallow parsing, and index updates.
       *
       * Typically completes in <1s, but 5s provides buffer for system load.
       */
      val PROCESSING_TIMEOUT = 5.seconds
    }
  }

  object Temporary {
    /**
     * [task Note NOT found for id that we got from indexed search result](thorg://notes/akkk6kvouh6ckic1kd9few0)
     * */
    val ODD_NOTE_ID = "1clkwpddzu86xe317z0j4q0"
  }

  object ThreadPool {
    object ThreadCount {
      val schedulerPool = 2
    }
  }

  class Search {
    companion object {
      const val DEFAULT_MAX_RESULTS_TO_COLLECT = 50
      const val DEFAULT_SECONDARY_QUERY_RESULT_THRESHOLD = 30
      const val RECENTLY_USED_NOTES_QUERY_LIMIT = 150
    }
  }

  object TestConstants {
    object Delay {
      /**
       * [Modify Events take about 500ms, create about 20ms to be detected By DirWatcher](thorg://notes/oupaxlyt0va98romyo9vfcf) */
      val FOR_EVENT_SYSTEM_TO_RECEIVE_FILE_CHANGE_EVENT = 550.milliseconds
      val FOR_EVENT_SYSTEM_TO_RECEIVE_FILE_CHANGE_EVENT_IN_ENDURANCE_TEST = FOR_EVENT_SYSTEM_TO_RECEIVE_FILE_CHANGE_EVENT
    }
  }

  class Initialization {
    companion object {
      /** I would not think someone would wait over 2 minutes for initialization to actually happen
      and if we ever get there we should time out. */
      val INITIALIZATION_TIMEOUT = 2.minutes
      val INITIALIZATION_LOG_INTERVAL_ON_FLAG = 10.seconds
    }
  }

  companion object {
    const val FRONT_MATTER_SEPARATOR = "---"
  }
}
