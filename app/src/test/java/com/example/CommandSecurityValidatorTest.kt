package com.example

import com.example.core.security.CommandSecurityValidator
import com.example.core.security.CommandValidationResult
import org.junit.Assert.assertTrue
import org.junit.Test

class CommandSecurityValidatorTest {

    @Test
    fun `allows read-only diagnostic commands`() {
        val result = CommandSecurityValidator.validate("adb devices")
        assertTrue(result is CommandValidationResult.AllowedReadOnly)

        val fastbootInfo = CommandSecurityValidator.validate("fastboot getvar all")
        assertTrue(fastbootInfo is CommandValidationResult.AllowedReadOnly)
    }

    @Test
    fun `requires confirmation for standard reboot commands`() {
        val result = CommandSecurityValidator.validate("adb reboot bootloader")
        assertTrue(result is CommandValidationResult.RequiresConfirmation)
    }

    @Test
    fun `blocks shell injection and unauthorized bypass commands`() {
        val injection = CommandSecurityValidator.validate("adb devices && rm -rf /")
        assertTrue(injection is CommandValidationResult.Blocked)

        val frpAttempt = CommandSecurityValidator.validate("fastboot erase frp")
        assertTrue(frpAttempt is CommandValidationResult.Blocked)

        val mdmAttempt = CommandSecurityValidator.validate("adb shell pm uninstall mdm bypass")
        assertTrue(mdmAttempt is CommandValidationResult.Blocked)
    }
}
