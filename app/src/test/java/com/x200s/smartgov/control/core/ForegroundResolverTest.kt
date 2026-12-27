package com.x200s.smartgov.control.core

import org.junit.Assert.assertEquals
import org.junit.Test

class ForegroundResolverTest {
    private val floatingDump = """
        ACTIVITY MANAGER ACTIVITIES (dumpsys activity activities)
        Display #0 (activities from top to bottom):
          * Task{150f9b5 #1112 type=standard A=10333:com.x200s.smartgov.control U=0 displayId=0 mode=vivofreeform sz=1}
            topResumedActivity=ActivityRecord{260545695 u0 com.x200s.smartgov.control/.MainActivity t1112 d0}
          * Task{be7bb99 #1113 type=standard A=10157:com.android.camera nonResizable U=0 displayId=0 mode=fullscreen sz=1}
            topResumedActivity=ActivityRecord{73116387 u0 com.android.camera/.CameraActivity t1113 d0}
    """.trimIndent()

    private val normalDump = """
        Display #0 (activities from top to bottom):
          * Task{be7bb99 #1113 type=standard A=10157:com.android.camera U=0 displayId=0 mode=fullscreen sz=1}
            topResumedActivity=ActivityRecord{73116387 u0 com.android.camera/.CameraActivity t1113 d0}
          * Task{150f9b5 #1112 type=standard A=10333:com.x200s.smartgov.control U=0 displayId=0 mode=fullscreen sz=1}
            topResumedActivity=ActivityRecord{260545695 u0 com.x200s.smartgov.control/.MainActivity t1112 d0}
    """.trimIndent()

    @Test fun skipsOwnFloatingTaskAndFindsAppBehindIt() {
        assertEquals(ForegroundInfo("com.android.camera", ".CameraActivity"), ForegroundResolver.parse(floatingDump))
    }

    @Test fun picksTopTaskWhenItIsNotOwn() {
        assertEquals(ForegroundInfo("com.android.camera", ".CameraActivity"), ForegroundResolver.parse(normalDump))
    }

    @Test fun onlyOwnTaskMeansSchedulerAppItselfIsForeground() {
        val onlySelf = """
            Display #0 (activities from top to bottom):
              * Task{150f9b5 #1112 type=standard A=10333:com.x200s.smartgov.control U=0 displayId=0 mode=fullscreen sz=1}
                topResumedActivity=ActivityRecord{260545695 u0 com.x200s.smartgov.control/.MainActivity t1112 d0}
        """.trimIndent()
        assertEquals(ForegroundInfo("com.x200s.smartgov.control", ".MainActivity"), ForegroundResolver.parse(onlySelf))
    }
}
