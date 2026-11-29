# Linux environment

Reproducible Debian-based development environment and packaging for Hiki.

## Scripts

| Script                 | Purpose                                                     |
| ---------------------- | ----------------------------------------------------------- |
| `scripts/bootstrap.sh` | Installs toolchains (Rust, Node, Python, JDK, native tools) |
| `scripts/build.sh`     | Builds every component, optionally only affected ones       |
| `scripts/test.sh`      | Runs the full test suite                                    |

All scripts support `--help`. Destructive or network operations require `--yes`, and `--dry-run`
prints the commands without executing them.

```bash
linux/scripts/bootstrap.sh --yes
linux/scripts/build.sh --selective
linux/scripts/test.sh
```

## Debian packaging

The Debian source package lives at the repository root (`debian/`) so it can build the
workspace. It produces the `hiki-ffi` package: the C ABI shared library and its header.

```bash
sudo apt install debhelper cargo rustc
dpkg-buildpackage -us -uc -b
```

Run packaging from the repository root.

The package installs `libhiki_ffi.so` and `/usr/include/hiki.h` so native hosts and the Android JNI
bridge can link against the same ABI.
