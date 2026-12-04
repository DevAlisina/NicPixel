# Architecture

The application uses Android Views and Material Components. MainActivity manages foreground polling and navigation. CellReading converts platform cell objects into display values. HistoryStore owns the SQLite database. SignalChart renders recent registered-cell measurements.

On API 29 and later, polling uses requestCellInfoUpdate; earlier devices use getAllCellInfo. The modem controls update frequency and reported neighbors. Unavailable measurements are displayed as a dash. The app does not request privileged network scanning or internet access.

## Verification

Test permission denial, approximate-only permission, disabled location, airplane mode, single and dual SIM, LTE and NR, rotation, dark theme, and history deletion on physical devices. Dual-SIM attribution and per-cell charts are future improvements.
