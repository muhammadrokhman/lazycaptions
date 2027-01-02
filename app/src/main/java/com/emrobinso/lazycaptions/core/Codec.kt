package com.emrobinso.lazycaptions.core

import org.json.JSONArray
import org.json.JSONObject

/** Bentuk JSON sama dengan cadangan versi HTML. */
object Codec {
    private fun JSONObject.str(k: String) = if (isNull(k)) "" else optString(k, "")
    private fun JSONObject.strOrNull(k: String) = str(k).ifEmpty { null }
    private fun <T> JSONArray?.objects(f: (JSONObject) -> T): List<T> =
        if (this == null) emptyList() else (0 until length()).map { f(getJSONObject(it)) }

    private fun <T> array(list: List<T>, f: (T) -> Any) = JSONArray().also { a -> list.forEach { a.put(f(it)) } }
    private fun obj(vararg pairs: Pair<String, Any?>) = JSONObject().also { o -> pairs.forEach { (k, v) -> if (v != null) o.put(k, v) } }
    private fun map(m: Map<String, String>) = JSONObject().also { o -> m.forEach { (k, v) -> o.put(k, v) } }
    private fun JSONObject?.stringMap(): Map<String, String> =
        if (this == null) emptyMap() else keys().asSequence().associateWith { get(it) as? String ?: error("Nilai bukan teks") }

    private fun message(m: Message) = obj(
        "role" to m.role, "text" to m.text, "model" to m.model,
        "files" to array(m.files) { obj("name" to it.name, "text" to it.text) },
    )

    private fun toMessage(o: JSONObject) = Message(
        o.getString("role"), o.str("text"),
        o.optJSONArray("files").objects { Attachment(it.str("name"), it.str("text")) },
        o.strOrNull("model"),
    )

    private fun product(p: Product) = obj(
        "id" to p.id, "name" to p.name, "files" to map(p.files), "img" to p.img, "sid" to p.sid,
        "sessions" to array(p.sessions) { s -> obj("id" to s.id, "name" to s.name, "chat" to array(s.chat, ::message)) },
    )

    private fun toProduct(o: JSONObject): Product {
        var sessions = o.optJSONArray("sessions").objects { s ->
            Session(s.getString("id"), s.str("name"), s.getJSONArray("chat").objects(::toMessage))
        }
        if (sessions.isEmpty()) sessions = listOf(Session(uid(), "Sesi 1", o.getJSONArray("chat").objects(::toMessage)))
        return Product(
            o.getString("id"), o.getString("name"), o.getJSONObject("files").stringMap(),
            sessions, o.strOrNull("sid") ?: sessions.first().id, o.strOrNull("img"),
        )
    }

    private fun prompt(p: Prompt) = obj(
        "id" to p.id, "text" to p.text, "name" to p.name, "icon" to p.icon,
        "global" to p.global, "fav" to p.fav, "pid" to p.pid,
    )

    private fun toPrompt(o: JSONObject): Prompt {
        val pid = o.strOrNull("pid")
        return Prompt(
            o.strOrNull("id") ?: uid(), o.getString("text"), o.str("name"), o.strOrNull("icon") ?: "💬",
            o.optBoolean("global", pid == null), o.optBoolean("fav"), pid,
        )
    }

    private fun shared(db: Db) = obj(
        "products" to array(db.products, ::product),
        "prompts" to array(db.prompts, ::prompt),
        "global" to map(db.global),
        "icons" to map(db.icons),
        "captions" to array(db.captions) {
            obj("id" to it.id, "pid" to it.pid, "pname" to it.pname, "text" to it.text, "sudut" to it.sudut,
                "status" to it.status, "created" to it.created, "model" to it.model, "posted" to it.posted)
        },
        "links" to array(db.links) { obj("id" to it.id, "pid" to it.pid, "url" to it.url, "shop" to it.shop, "varian" to it.varian) },
        "mixes" to array(db.mixes) { m -> obj("id" to m.id, "pid" to m.pid, "name" to m.name, "ids" to array(m.ids) { it }) },
    )

    /** Cadangan: tanpa setelan dan API key. */
    fun backup(db: Db): String = shared(db).toString()

    fun encode(db: Db): String = shared(db).apply {
        put("active", db.active ?: JSONObject.NULL)
        put("cfgs", JSONObject().also { o ->
            db.cfgs.forEach { (k, c) -> o.put(k, obj("base" to c.base, "model" to c.model, "key" to c.key)) }
        })
        put("custom", array(db.custom) { obj("id" to it.id, "name" to it.name) })
        put("prov", db.prov)
        put("auto", db.auto)
        put("grid", db.grid)
        put("lastShop", db.lastShop)
        put("folders", map(db.folders))
        put("marks", array(db.marks) { obj("pid" to it.pid, "folder" to it.folder, "uri" to it.uri, "name" to it.name) })
        put("draftRoot", db.draftRoot ?: JSONObject.NULL)
    }.toString()

    private fun merge(base: Db, j: JSONObject): Db {
        val products = j.getJSONArray("products").objects(::toProduct)
        require(products.all { "produk.md" in it.files || "produk.md" in (j.optJSONObject("global")?.stringMap() ?: emptyMap()) })
        val full = j.has("global")
        return base.copy(
            products = products,
            prompts = j.optJSONArray("prompts").objects(::toPrompt),
            global = if (full) j.getJSONObject("global").stringMap() else base.global,
            icons = if (full) j.optJSONObject("icons").stringMap() else base.icons,
            captions = if (!full) base.captions else j.optJSONArray("captions").objects {
                Caption(
                    it.getString("id"), it.str("pid"), it.str("pname"), it.str("text"), it.str("sudut"),
                    it.strOrNull("status") ?: "draf", it.optLong("created"), it.strOrNull("model"),
                    if (it.isNull("posted")) null else it.optLong("posted"),
                )
            },
            links = j.optJSONArray("links").objects {
                Link(it.getString("id"), it.str("pid"), it.str("url"), it.str("shop"), it.str("varian"))
            },
            mixes = j.optJSONArray("mixes").objects { m ->
                val ids = m.getJSONArray("ids")
                Mix(m.getString("id"), m.str("pid"), m.str("name"), (0 until ids.length()).map { ids.getString(it) })
            },
        )
    }

    /** Melempar exception bila cadangan tidak valid. */
    fun restore(current: Db, text: String): Db {
        val t = text.trim().removePrefix("\uFEFF")
        val j = if (t.startsWith("[")) JSONObject().put("products", JSONArray(t)) else JSONObject(t)
        return merge(current, j).copy(active = null)
    }

    fun decode(text: String): Db {
        val j = JSONObject(text)
        val cfgs = j.optJSONObject("cfgs")
        return merge(initialDb(), j).copy(
            active = j.strOrNull("active"),
            cfgs = cfgs?.keys()?.asSequence()?.associateWith { k ->
                val c = cfgs.getJSONObject(k)
                Config(c.str("base"), c.str("model"), c.str("key"))
            } ?: emptyMap(),
            custom = j.optJSONArray("custom").objects { CustomProvider(it.getString("id"), it.str("name")) },
            prov = j.strOrNull("prov") ?: "or",
            auto = j.optBoolean("auto", true),
            grid = j.optBoolean("grid"),
            lastShop = j.str("lastShop"),
            folders = j.optJSONObject("folders").stringMap(),
            marks = j.optJSONArray("marks").objects { Mark(it.str("pid"), it.str("folder"), it.str("uri"), it.str("name")) },
            draftRoot = j.strOrNull("draftRoot"),
        )
    }
}
