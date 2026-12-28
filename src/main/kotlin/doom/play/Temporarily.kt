package doom.play

import kotlin.reflect.KMutableProperty0

/** Gives a [property] another [value] only while the [action] runs. Its old value comes back whatever happens. */
internal inline fun <T, R> temporarily(property: KMutableProperty0<T>, value: T, action: () -> R): R {
    val before = property.get()
    property.set(value)
    try {
        return action()
    } finally {
        property.set(before)
    }
}
