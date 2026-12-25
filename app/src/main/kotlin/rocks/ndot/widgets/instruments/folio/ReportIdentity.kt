package rocks.ndot.widgets.instruments.folio

internal val reportHostName: String
    get() = rocks.ndot.widgets.BuildConfig.READING_APP_NAME.let {
        if (it == "Page Trace") "PageTrace" else it
    }
