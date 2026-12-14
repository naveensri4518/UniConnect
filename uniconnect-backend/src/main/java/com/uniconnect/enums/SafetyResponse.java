package com.uniconnect.enums;

/** Answer to the safety check on Screen 2. Anything other than SAFE skips AI classification. */
public enum SafetyResponse {
    SAFE,
    IMMEDIATE_DANGER,
    NEED_IMMEDIATE_HELP
}
