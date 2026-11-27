package co.edu.sena.agrosoft.core.ui

import co.edu.sena.agrosoft.getPlatform

val esIos: Boolean by lazy { !getPlatform().name.startsWith("Android") }
