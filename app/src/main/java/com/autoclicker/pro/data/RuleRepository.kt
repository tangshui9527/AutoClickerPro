package com.autoclicker.pro.data

import android.content.Context
import com.autoclicker.pro.model.Rule
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.io.File

class RuleRepository(context: Context) {

    private val file = File(context.filesDir, "rules.json")
    private val gson = Gson()

    fun loadAll(): MutableList<Rule> {
        if (!file.exists()) return mutableListOf()
        val json = file.readText()
        val type = object : TypeToken<MutableList<Rule>>() {}.type
        return gson.fromJson(json, type) ?: mutableListOf()
    }

    fun saveAll(rules: List<Rule>) {
        file.writeText(gson.toJson(rules))
    }

    fun save(rule: Rule) {
        val rules = loadAll()
        val idx = rules.indexOfFirst { it.id == rule.id }
        if (idx >= 0) rules[idx] = rule else rules.add(rule)
        saveAll(rules)
    }

    fun delete(ruleId: String) {
        val rules = loadAll()
        rules.removeAll { it.id == ruleId }
        saveAll(rules)
    }
}
