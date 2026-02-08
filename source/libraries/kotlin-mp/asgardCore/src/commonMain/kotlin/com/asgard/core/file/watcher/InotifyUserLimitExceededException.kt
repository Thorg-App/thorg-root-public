package com.asgard.core.file.watcher

import com.asgard.core.data.value.Val
import com.asgard.core.exception.base.usercaused.AsgardUserCausedException
import com.asgard.core.thorgSpecific.data.ThorgDocNoteId
import com.asgard.core.thorgSpecific.data.toVal

/**
 * Exception thrown when the Linux inotify user instance limit is exceeded.
 *
 * This typically occurs when too many file watchers are created, hitting the
 * system limit defined by fs.inotify.max_user_instances.
 *
 * Related documentation: [[ThorgDocNoteId.IncreaseInotifyLimitOnLinux]]
 */
class InotifyUserLimitExceededException(
  cause: Throwable,
) : AsgardUserCausedException(
    "User limit of inotify instances reached or too many open files",
    cause,
    ThorgDocNoteId.IncreaseInotifyLimitOnLinux.toVal("Instructions for increasing inotify limit on Linux"),
  )
