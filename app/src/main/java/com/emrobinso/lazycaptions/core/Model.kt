package com.emrobinso.lazycaptions.core

data class Attachment(val name: String, val text: String)
data class Message(val role: String, val text: String, val files: List<Attachment> = emptyList(), val model: String? = null)
data class Session(val id: String, val name: String, val chat: List<Message> = emptyList())
data class Product(
    val id: String,
    val name: String,
    val files: Map<String, String>,
    val sessions: List<Session>,
    val sid: String,
    val img: String? = null,
) {
    val session: Session get() = sessions.firstOrNull { it.id == sid } ?: sessions.first()
}

data class Prompt(
    val id: String,
    val text: String,
    val name: String = "",
    val icon: String = "💬",
    val global: Boolean = false,
    val fav: Boolean = false,
    val pid: String? = null,
)

data class Caption(
    val id: String,
    val pid: String,
    val pname: String,
    val text: String,
    val sudut: String = "",
    val status: String = "draf",
    val created: Long = 0,
    val model: String? = null,
    val posted: Long? = null,
)

data class Link(val id: String, val pid: String, val url: String, val shop: String, val varian: String = "")
data class Mix(val id: String, val pid: String, val name: String, val ids: List<String>)
data class Config(val base: String = "", val model: String = "", val key: String = "")
data class CustomProvider(val id: String, val name: String)

data class Db(
    val products: List<Product> = emptyList(),
    val active: String? = null,
    val prompts: List<Prompt> = emptyList(),
    val global: Map<String, String> = emptyMap(),
    val icons: Map<String, String> = emptyMap(),
    val captions: List<Caption> = emptyList(),
    val links: List<Link> = emptyList(),
    val mixes: List<Mix> = emptyList(),
    val cfgs: Map<String, Config> = emptyMap(),
    val custom: List<CustomProvider> = emptyList(),
    val prov: String = "or",
    val auto: Boolean = true,
    val grid: Boolean = false,
    val lastShop: String = "",
    /** Setelan perangkat (URI lokal), tidak ikut cadangan. */
    val folders: Map<String, String> = emptyMap(),
    val marks: List<Mark> = emptyList(),
    val draftRoot: String? = null,
) {
    val current: Product? get() = products.firstOrNull { it.id == active }
}
