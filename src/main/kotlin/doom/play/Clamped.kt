package doom.play

import kotlin.properties.ReadWriteProperty
import kotlin.reflect.KProperty

/** A property that never leaves its [range]: what goes past an end stays there. */
class Clamped(private var value: Int, private val range: IntRange) : ReadWriteProperty<Any?, Int> {
    override fun getValue(thisRef: Any?, property: KProperty<*>): Int = value

    override fun setValue(thisRef: Any?, property: KProperty<*>, value: Int) {
        this.value = value.coerceIn(range)
    }
}
