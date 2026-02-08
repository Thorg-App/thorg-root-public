package com.asgard.core.misc

import com.asgard.core.annotation.AnchorPoint
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/**
 * SLA for to represent in how long the file watcher is supposed to detect
 * all the file changes that are related to this batch of files. */
data class FileWatcherBatchDetectionSLA(
  val howLongToWaitFor: Duration,
  val howManyFiles: Int,
)

/** Service level agreements. */
class SLA {
  companion object FileWatcher {
    val DetectionAfterSingleFileChange: Duration = 1.seconds
    val DetectionAfterSingleFileAddition: Duration = 1.seconds

    @AnchorPoint("anchor_point.bzjd87zanZN5LSZapNLZc3XR")
    val batchDetectionSLA =
      listOf(
        FileWatcherBatchDetectionSLA(2.seconds, 100),
        FileWatcherBatchDetectionSLA(2.seconds, 500),
        // Note we have ran into issues with 1000 files test with
        // [kfswatch](thorg://notes/rta01bjfi52kftlv6ejtu98) on macOS (only
        // catching 602 events out of added 1000 files on M2-Pro laptop).
        // However, [Directory Watcher](thorg://notes/7qhk23wq2k6wkehzvjvakm2) implementation
        // appears to be able to handle 1000+ files quite well.
        FileWatcherBatchDetectionSLA(6.seconds, 1000),

        // Relaxing this further so that we can run this in parallel while working on linux
        // FileWatcherBatchDetectionSLA(8.seconds, 2000),

        // Commented this out to be able to run on linux
        //  FileWatcherBatchDetectionSLA(10.seconds, 3000),

        // DirectoryFileWatcher is not stable at 5000 events either, for now will just disable this SLA
        // We could have a couple of tries on DirectoryFileWatcher test but ultimately we have to be
        // be prepared for DirectoryFileWatcher not to catch events reliably at high number of files changes
        // and we MUST send events ourselves when we know about them (when we are making modifications).
        //
        // FileWatcherBatchDetectionSLA(20.seconds, 5000),
        // DirectoryFileWatcher appears to have intermittent failures at 10,000 files
        // ```
        // com.asgard.core.file.watcher.impl.DirectoryWatcherFileWatcherImplLoadTest[jvm] > GIVEN directory that is monitored by file watcher[jvm] > WHEN adding batch of howManyFiles=[10000] THEN file watcher should detect all files under 1m[jvm] FAILED
        // ```
        // Given that it's likely going to be very uncommon use case of modifying 10,000 files, for now
        // disabling this SLA testing. Also note, when we initialize a repo with over 10,000 files we
        // don't have file watcher dependency, so it's not a blocker to initialzie with 10K+ files.
        //
        // FileWatcherBatchDetectionSLA(60.seconds, 10000),
      )
  }
}
