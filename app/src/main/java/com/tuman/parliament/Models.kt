package com.tuman.parliament

data class Candidate(
    val id: String,
    val name: String,
    val role: String,
    val bioAndViews: String,
    val pros: String,
    val cons: String,
    val proRussiaVector: Int,  // -100 (Запад) .. +100 (РФ)
    val ideologyAxis: Int,     // -100 (Левые) .. +100 (Правые)
    val authoritarianism: Int, // 0 (Демократия) .. 100 (Автократия)
    val corruptionMod: Float,
    val frontMod: Float,
    val socialMod: Float,
    val hatredShock: Float,
    var popularity: Float
)

data class BudgetItem(
    val id: Int,
    var name: String,
    val category: Int, // 0=Силовой, 1=Антикоррупция/СБУ, 2=Пропаганда, 3=Социалка, 4=Инфраструктура
    var allocation: Float = 100f
)

data class IndustryItem(
    val id: Int,
    val name: String,
    val costBln: Double,
    var count: Int
)

data class PendingBill(
    val author: String,
    val title: String,
    val budgetCat: Int,
    val delta: Float,
    val hatredImpact: Float,
    val inflationImpact: Float,
    val trustForYes: Float
)
