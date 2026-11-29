/* C smoke test for the Hiki ABI: dispatches a capabilities request and checks the response. */
#include <stdio.h>
#include <string.h>

#include "hiki.h"

int main(void) {
    if (hiki_abi_version() < 1u || hiki_api_version() != 1u) {
        fprintf(stderr, "unexpected ABI or API version\n");
        return 1;
    }

    const char *request =
        "{\"api\":\"hiki\",\"version\":1,\"id\":\"smoke\","
        "\"op\":{\"op\":\"system_capabilities\"}}";

    char *response = NULL;
    int32_t status = hiki_dispatch(request, &response);
    if (status != 0 || response == NULL) {
        fprintf(stderr, "dispatch failed with status %d\n", (int)status);
        return 1;
    }

    int ok = strstr(response, "\"status\":\"ok\"") != NULL;
    if (!ok) {
        fprintf(stderr, "unexpected response: %s\n", response);
    }

    hiki_string_free(response);

    char *invalid = NULL;
    if (hiki_dispatch(NULL, &invalid) != 0 || invalid == NULL) {
        fprintf(stderr, "null request did not produce an error response\n");
        hiki_string_free(invalid);
        return 1;
    }
    int rejected = strstr(invalid, "\"code\":\"protocol_error\"") != NULL;
    if (!rejected) {
        fprintf(stderr, "unexpected null-request response: %s\n", invalid);
    }
    hiki_string_free(invalid);

    return (ok && rejected) ? 0 : 1;
}
