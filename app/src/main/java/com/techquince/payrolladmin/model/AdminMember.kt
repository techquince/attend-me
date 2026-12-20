package com.techquince.payrolladmin.model

data class AdminMember(
    val name: String,
    val mobile: String,
    var role: String,
    var branchName: String
)