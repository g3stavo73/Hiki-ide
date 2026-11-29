/*
 * Hiki IDE C ABI.
 *
 * Include this header and link against libhiki_ffi. Every response string is owned by the library
 * and must be released with hiki_string_free().
 */
#ifndef HIKI_H
#define HIKI_H

#include <stdint.h>

#ifdef __cplusplus
extern "C" {
#endif

/* Incremented only for incompatible changes to the exported functions. */
uint32_t hiki_abi_version(void);

/* Hiki API major version implemented by the library. */
uint32_t hiki_api_version(void);

/*
 * Dispatches a JSON request envelope and writes a newly allocated JSON response.
 *
 * Returns 0 when a response was produced, -1 when out_response is null and -2 when an
 * internal panic was caught. Invalid requests still produce a JSON protocol_error response
 * and return 0. Whenever the return value is 0, the caller owns *out_response and must call
 * hiki_string_free() on it.
 */
int32_t hiki_dispatch(const char *request, char **out_response);

/* Frees a string allocated by this library. Passing NULL is allowed. */
void hiki_string_free(char *string);

#ifdef __cplusplus
}
#endif

#endif /* HIKI_H */
