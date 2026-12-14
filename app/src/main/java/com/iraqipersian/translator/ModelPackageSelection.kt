package com.iraqipersian.translator

/**
 * Pure validation for the six user-selected model documents.
 * It deliberately validates display names only; file contents are verified
 * later by ModelPackageIntegrity before activation.
 */
data class ModelPackageSelectionResult(
    val isValid: Boolean,
    val missingNames: Set<String>,
    val unexpectedNames: Set<String>,
    val duplicateNames: Set<String>,
    val invalidEntryCount: Int
)

object ModelPackageSelection {
    fun inspect(
        selectedNames: List<String?>,
        expectedNames: Set<String>
    ): ModelPackageSelectionResult {
        val validNames = selectedNames.filterNotNull().filter { it.isNotBlank() }
        val counts = validNames.groupingBy { it }.eachCount()
        val duplicates = counts.filterValues { it > 1 }.keys
        val uniqueNames = counts.keys
        val missing = expectedNames - uniqueNames
        val unexpected = uniqueNames - expectedNames
        val invalidEntries = selectedNames.count { it.isNullOrBlank() }

        val valid = selectedNames.size == expectedNames.size &&
            invalidEntries == 0 &&
            duplicates.isEmpty() &&
            missing.isEmpty() &&
            unexpected.isEmpty()

        return ModelPackageSelectionResult(
            valid,
            missing,
            unexpected,
            duplicates,
            invalidEntries
        )
    }
}
