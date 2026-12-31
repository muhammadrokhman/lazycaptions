# Aturan Kotlin

- Ikuti Kotlin official code style (`kotlin.code.style=official`).
- Utamakan `val` dan data immutable.
- Hindari `!!`; tangani null secara eksplisit.
- Coroutine terikat pada scope berumur jelas (mis. `viewModelScope`); jangan `GlobalScope`.
- Jangan telan exception; `CancellationException` harus diteruskan.
- State UI berupa `StateFlow` hanya-baca dari ViewModel.
- Teks untuk pengguna berada di `res/values/strings.xml`.
