package io.github.gumlaybeg.op.utils

fun reportException(throwable: Throwable) {
    throwable.printStackTrace()
    AppLogStore.logException(throwable, tag = "Exception")
}

fun reportException(
    throwable: Throwable,
    tag: String,
    category: AppLogCategory = AppLogStore.inferCategory(tag, AppLogLevel.ERROR),
) {
    throwable.printStackTrace()
    AppLogStore.logException(throwable, tag = tag, category = category)
}
