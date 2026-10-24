package com.example.gasolineras.core.utils

/**
 * Public URL of the privacy policy (the site of docs/sitio-publico, see its LEEME.md). Empty until the domain exists:
 * with no URL the settings sheet shows no link.
 */
const val PRIVACY_POLICY_URL = ""

/** [url] when it is a usable https link, null otherwise. */
fun privacyPolicyLink(url: String = PRIVACY_POLICY_URL): String? =
    url.trim().takeIf { it.startsWith("https://") }
