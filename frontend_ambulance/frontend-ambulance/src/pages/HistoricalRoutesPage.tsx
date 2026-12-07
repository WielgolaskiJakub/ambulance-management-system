import { useEffect, useRef, useState, } from "react";
import {
    getAmbulancesForRecovery,
    getDriversForRecovery,
    type RecoveryDriverOption,
    createHistoricalRoute
} from "../api/recoveryApi";
import { isAxiosError } from "axios";
import { getShiftsForDate } from "../api/shiftsApi";
import type { AmbulanceResponse } from "../types/ambulance";
import type { ShiftResponse } from "../types/shift";
import "./RecoveryRoutesPage.css";
import "./HistoricalRoutesPage.css";
import { getTransportOrdersQueue } from "../api/transportOrdersApi";
import type { TransportOrderResponse } from "../types/transportOrder";
import type { HistoricalRouteOrderRequest } from "../types/route";
import { getAllUsers } from "../api/userApi";
import type { UserResponse } from "../types/user";
import type { CreateHistoricalRouteRequest } from "../types/route";


const formatShiftTime = new Intl.DateTimeFormat("pl-PL", {
    dateStyle: "short",
    timeStyle: "short",
});

const paperOrderTypes = {
    CONSULTATION: "Konsultacja",
    DIAGNOSTIC_TEST: "Badanie diagnostyczne",
    HOSPITAL_TRANSFER: "Transport między szpitalami",
    DISCHARGE_HOME: "Transport do domu",
    RETURN_TRANSPORT: "Transport powrotny",
    MEDICAL_DOCUMENTATION: "Dokumentacja medyczna",
    DOCTOR_TRANSPORT: "Transport lekarza",
    PHARMACY_SUPPLY: "Zaopatrzenie apteczne",
    TECHNICAL_TRANSPORT: "Transport techniczny",
    OTHER: "Inny",
};

const paperOrderSources = {
    WARD: "Oddział",
    HOSPITAL_EMERGENCY_DEPARTMENT: "SOR",
    NIGHT_MEDICAL_ASSISTANCE: "NPL",
    PRIMARY_HEALTH_CARE: "POZ",
    SPECIALIST_CLINIC: "Poradnia specjalistyczna",
    MANAGEMENT: "Dyrekcja",
};

const paperOrderPriorities = {
    LOW: "Niski",
    MEDIUM: "Średni",
    HIGH: "Wysoki",
    URGENT: "Pilny",
};

const historicalCancelReasons = {
    CANCELLED_BY_WARD: "Odwołane przez oddział",
    CANCELLED_BY_DOCTOR: "Odwołane przez lekarza",
    PATIENT_USED_OWN_TRANSPORT: "Pacjent skorzystał z własnego transportu",
    PATIENT_TAKEN_BY_EXTERNAL_TRANSPORT: "Pacjenta zabrał inny transport",
    PATIENT_REFUSED_TRANSPORT: "Pacjent odmówił transportu",
    PATIENT_NOT_READY: "Pacjent niegotowy do transportu",
    PATIENT_NOT_FOUND: "Nie zastano pacjenta",
    WRONG_ORDER_DATA: "Błędne dane zlecenia",
    DUPLICATE_ORDER: "Powielone zlecenie",
    OTHER: "Inny powód",
};

function HistoricalOrderFields({
    rowId,
    availableOrders,
}: {
    rowId: number;
    availableOrders: TransportOrderResponse[];
}) {
    const [mode, setMode] = useState<"existing" | "paper">(
        availableOrders.length > 0 ? "existing" : "paper"
    );
    const [action, setAction] = useState("");

    return (
        <fieldset>
            <legend>Zlecenie</legend>

            <label>
                Sposób dodania
                <select
                    name={`orders.${rowId}.orderMode`}
                    value={mode}
                    onChange={(event) =>
                        setMode(event.currentTarget.value === "paper" ? "paper" : "existing")
                    }
                >
                    <option value="existing" disabled={availableOrders.length === 0}>
                        Wybierz z harmonogramu
                    </option>
                    <option value="paper">Dodaj z papieru</option>
                </select>
            </label>

            {mode === "existing" ? (
                <label>
                    Zlecenie z harmonogramu
                    <select name={`orders.${rowId}.transportOrderId`} defaultValue="" required>
                        <option value="">Wybierz zlecenie</option>
                        {availableOrders.map((order) => (
                            <option key={order.id} value={order.id}>
                                {order.orderNumber ?? `Zlecenie #${order.id}`}
                                {" · "}
                                {order.pickupAddress ?? "Brak adresu odbioru"}
                                {" → "}
                                {order.destinationAddress ?? "Brak adresu docelowego"}
                            </option>
                        ))}
                    </select>
                </label>
            ) : (
                <>
                    <label>
                        Numer papierowy
                        <input name={`orders.${rowId}.paperOrderNumber`} maxLength={100} required />
                    </label>

                    <label>
                        Typ zlecenia
                        <select name={`orders.${rowId}.orderType`} defaultValue="" required>
                            <option value="">Wybierz typ</option>
                            {Object.entries(paperOrderTypes).map(([value, label]) => (
                                <option key={value} value={value}>{label}</option>
                            ))}
                        </select>
                    </label>

                    <label>
                        Źródło zlecenia
                        <select name={`orders.${rowId}.source`} defaultValue="" required>
                            <option value="">Wybierz źródło</option>
                            {Object.entries(paperOrderSources).map(([value, label]) => (
                                <option key={value} value={value}>{label}</option>
                            ))}
                        </select>
                    </label>

                    <label>
                        Priorytet
                        <select name={`orders.${rowId}.priority`} defaultValue="" required>
                            <option value="">Wybierz priorytet</option>
                            {Object.entries(paperOrderPriorities).map(([value, label]) => (
                                <option key={value} value={value}>{label}</option>
                            ))}
                        </select>
                    </label>

                    <label>
                        Adres startowy
                        <input name={`orders.${rowId}.pickupAddress`}
                            defaultValue={"Szpital Wołomin"}
                            maxLength={255}
                            required />
                    </label>

                    <label>
                        Adres końcowy
                        <input name={`orders.${rowId}.destinationAddress`} required />
                    </label>

                    <label>
                        Uwagi (opcjonalnie)
                        <textarea name={`orders.${rowId}.description`} rows={2} maxLength={1000} />
                    </label>
                </>
            )}
            <label>
                Wynik realizacji
                <select
                    name={`orders.${rowId}.action`}
                    value={action}
                    onChange={(event) => setAction(event.currentTarget.value)}
                    required
                >
                    <option value="">Wybierz wynik</option>
                    <option value="COMPLETE">Zrealizowane</option>
                    <option value="WAITING_FOR_PICKUP">Oczekuje na odbiór</option>
                    <option value="CANCEL">Anulowane</option>
                </select>
            </label>

            {action === "CANCEL" && (
                <>
                    <label>
                        Powód anulowania
                        <select name={`orders.${rowId}.cancelReason`} defaultValue="" required>
                            <option value="">Wybierz powód</option>
                            {Object.entries(historicalCancelReasons).map(([value, label]) => (
                                <option key={value} value={value}>{label}</option>
                            ))}
                        </select>
                    </label>

                    <label>
                        Uwagi do anulowania (opcjonalnie)
                        <textarea name={`orders.${rowId}.cancelDescription`} rows={2} />
                    </label>
                </>
            )}
        </fieldset>
    );
}

const crewSources = {
    SHIFT_TEAM: "Załoga dyżuru",
    SUPPORT_SHIFT_TEAM: "Załoga wspierająca",
    HOSPITAL_STAFF: "Personel szpitala",
    SOR_STAFF: "Personel SOR",
    NPL: "NPL",
    POZ: "POZ",
    OTHER: "Inne",
} as const;

const crewRoles = {
    SANITARY_WORKER: "Sanitariusz",
    PARAMEDIC: "Ratownik medyczny",
    NURSE: "Pielęgniarka / pielęgniarz",
    DOCTOR: "Lekarz",
    OTHER: "Inna rola",
} as const;

function HistoricalCrewFields({
    rowId,
    users,
    onRemove,
}: {
    rowId: number;
    users: UserResponse[];
    onRemove: () => void;
}) {
    const [source, setSource] = useState("");
    const prefix = `crew.${rowId}`;
    const isSystemCrew = source === "SHIFT_TEAM" || source === "SUPPORT_SHIFT_TEAM";
    const isAnonymous = source === "NPL" || source === "POZ";

    return (
        <div>
            <fieldset>
                <legend>Członek załogi</legend>

                <label>
                    Skąd dołączyła osoba?
                    <select
                        name={`${prefix}.memberSource`}
                        value={source}
                        onChange={(event) => setSource(event.currentTarget.value)}
                        required
                    >
                        <option value="">Wybierz źródło</option>
                        {Object.entries(crewSources).map(([value, label]) => (
                            <option key={value} value={value}>{label}</option>
                        ))}
                    </select>
                </label>

                <label>
                    Rola
                    <select key={source} name={`${prefix}.memberRole`} defaultValue="" required>
                        <option value="">Wybierz rolę</option>
                        {Object.entries(crewRoles)
                            .filter(([value]) => !isAnonymous || value === "DOCTOR" || value === "NURSE")
                            .map(([value, label]) => (
                                <option key={value} value={value}>{label}</option>
                            ))}
                    </select>
                </label>

                {isSystemCrew && (
                    <label>
                        Pracownik
                        <select name={`${prefix}.userId`} defaultValue="" required>
                            <option value="">Wybierz pracownika</option>
                            {users.map((user) => (
                                <option key={user.id} value={user.id}>
                                    {user.firstName} {user.lastName}
                                </option>
                            ))}
                        </select>
                    </label>
                )}

                {source && !isSystemCrew && !isAnonymous && (
                    <label>
                        Imię i nazwisko
                        <input name={`${prefix}.memberName`} maxLength={255} required />
                    </label>
                )}
            </fieldset>

            <button type="button" onClick={onRemove}>Usuń osobę</button>
        </div>
    );
}

export function HistoricalRoutesPage() {
    const [shifts, setShifts] = useState<ShiftResponse[]>([]);
    const [ambulances, setAmbulances] = useState<AmbulanceResponse[]>([]);
    const [drivers, setDrivers] = useState<RecoveryDriverOption[]>([]);
    const [shiftId, setShiftId] = useState<number | null>(null);
    const [loading, setLoading] = useState(true);
    const [errorMessage, setErrorMessage] = useState("");
    const [availableOrders, setAvailableOrders] = useState<TransportOrderResponse[]>([]);
    const [orderRowIds, setOrderRowIds] = useState<number[]>([1]);
    const nextOrderRowId = useRef(2);
    const [saving, setSaving] = useState(false);
    const [saveError, setSaveError] = useState("");
    const [saveMessage, setSaveMessage] = useState("");
    const [users, setUsers] = useState<UserResponse[]>([]);
    const [crewRowIds, setCrewRowIds] = useState<number[]>([]);
    const nextCrewRowId = useRef(1);
    const [shiftDate, setShiftDate] = useState("");
    const [shiftsLoading, setShiftsLoading] = useState(false);
    const [shiftsError, setShiftsError] = useState("");
    const [hasPendingSave, setHasPendingSave] = useState(false);
    const [hasSubmissionConflict, setHasSubmissionConflict] = useState(false);


    const selectedShift = shifts.find((shift) => shift.id === shiftId);
    const crewCandidates = users.filter((user) => user.id !== selectedShift?.driverId);
    const pendingRequest = useRef<CreateHistoricalRouteRequest | null>(null);

    useEffect(() => {
        let active = true;

        async function loadOptions() {
            try {
                const [ambulanceData, driverData, orderData, userData] = await Promise.all([
                    getAmbulancesForRecovery(),
                    getDriversForRecovery(),
                    getTransportOrdersQueue(["NEW", "WAITING_FOR_PICKUP"]),
                    getAllUsers(),
                ]);

                if (active) {
                    setAmbulances(ambulanceData);
                    setAvailableOrders(orderData);
                    setDrivers(driverData);
                    setUsers(userData);
                }
            } catch {
                if (active) setErrorMessage("Nie udało się pobrać danych w formularzu.");
            } finally {
                if (active) setLoading(false);
            }
        }

        void loadOptions();

        return () => {
            active = false;
        };
    }, []);

    useEffect(() => {
        if (!shiftDate) return;
        let active = true;

        getShiftsForDate(shiftDate)
            .then((data) => {
                if (active) setShifts(data);
            })
            .catch(() => {
                if (active) setShiftsError("Nie udało się pobrać dyżurów dla wybranej daty.");
            })
            .finally(() => {
                if (active) setShiftsLoading(false);
            });

        return () => {
            active = false;
        }
    }, [shiftDate]);

    async function handleSubmit(event: React.SyntheticEvent<HTMLFormElement>) {
        event.preventDefault();
        if (shiftId === null || saving || hasSubmissionConflict) return;

        const form = event.currentTarget;
        const data = new FormData(form);
        const read = (name: string) => String(data.get(name) ?? "").trim();

        setSaveError("");
        setSaveMessage("");
        setSaving(true);

        const isRetry = pendingRequest.current !== null;

        try {
            if (pendingRequest.current === null) {
                const orders = orderRowIds.map((rowId): HistoricalRouteOrderRequest => {
                    const field = (name: string) => read(`orders.${rowId}.${name}`);
                    const action = field("action");

                    if (action !== "COMPLETE" && action !== "WAITING_FOR_PICKUP" && action !== "CANCEL") {
                        throw new Error("Wybierz wynik każdego zlecenia.");
                    }

                    const result: Omit<HistoricalRouteOrderRequest, "transportOrderId" | "paperOrder"> = {
                        action,
                        ...(action === "CANCEL"
                            ? {
                                cancelReason: field("cancelReason"),
                                cancelDescription: field("cancelDescription") || undefined,
                            }
                            : {}),
                    };

                    if (field("orderMode") === "paper") {
                        return {
                            ...result,
                            paperOrder: {
                                paperOrderNumber: field("paperOrderNumber"),
                                orderType: field("orderType"),
                                source: field("source"),
                                priority: field("priority"),
                                pickupAddress: field("pickupAddress"),
                                destinationAddress: field("destinationAddress"),
                                description: field("description") || undefined,
                            },
                        };
                    }

                    return {
                        ...result,
                        transportOrderId: Number(field("transportOrderId")),
                    };
                });
                type AdditionalMember = CreateHistoricalRouteRequest["additionalMembers"][number];

                const additionalMembers = crewRowIds.map((rowId): AdditionalMember => {
                    const prefix = `crew.${rowId}`;
                    const userId = read(`${prefix}.userId`);
                    const memberName = read(`${prefix}.memberName`);

                    return {
                        memberSource: read(`${prefix}.memberSource`) as keyof typeof crewSources,
                        memberRole: read(`${prefix}.memberRole`) as keyof typeof crewRoles,
                        ...(userId ? { userId: Number(userId) } : {}),
                        ...(memberName ? { memberName } : {}),
                    };
                });

                const request: CreateHistoricalRouteRequest = {
                    shiftId,
                    startAddress: read("startAddress"),
                    actualDestinationAddress: read("actualDestinationAddress"),
                    startedAt: read("startedAt"),
                    finishedAt: read("finishedAt"),
                    startOdometerKm: Number(read("startOdometerKm")),
                    finishOdometerKm: Number(read("finishOdometerKm")),
                    additionalMembers,
                    orders,
                    submissionId: crypto.randomUUID(),
                }

                pendingRequest.current = request;
            }

            await createHistoricalRoute(pendingRequest.current);
            pendingRequest.current = null;
            setHasPendingSave(false);

            setSaveMessage("Zapisano historyczny wyjazd.");
            setShiftId(null);
            setOrderRowIds([1]);
            setCrewRowIds([])
        } catch (error) {
            if (
                isAxiosError<{ code?: string }>(error) &&
                error.response?.status === 409 &&
                error.response.data?.code === "SUBMISSION_ID_CONFLICT"
            ) {
                setHasPendingSave(true);
                setHasSubmissionConflict(true);
                setSaveError(
                    "Zapis o tym indentyfikatorze już istnieje i zawiera inne dane. " +
                    "Sprawdź historię tras przed rozpoczęciem nowego zapisu."
                );
                return;
            }
            if (!isRetry && isAxiosError(error) && error.response?.status === 400) {
                pendingRequest.current = null;
            }
            setHasPendingSave(pendingRequest.current !== null);
            setSaveError(
                error instanceof Error ? error.message : "Nie udało się zapisać wyjazdu."
            );
        } finally {
            setSaving(false);
        }
    }
    return (
        <main className="recovery-routes-page historical-routes-page">
            <h1>Uzupełnianie historycznych wyjazdów</h1>
            {loading && <p role="status">Ładowanie danych formularza…</p>}
            {errorMessage && <p role="alert">{errorMessage}</p>}


            <label>
                Dzień wyjazdu
                <input
                    type="date"
                    value={shiftDate}
                    disabled={loading || saving || !!errorMessage || hasPendingSave}
                    onChange={(event) => {
                        const date = event.currentTarget.value;

                        setShiftDate(date);
                        setShiftId(null);
                        setShifts([]);
                        setOrderRowIds([1]);
                        setCrewRowIds([]);
                        setShiftsError("");
                        setShiftsLoading(date !== "");
                    }}
                />
            </label>

            {shiftsLoading && <p role="status">Ładowanie dyżurów…</p>}
            {shiftsError && <p role="alert">{shiftsError}</p>}
            {shiftDate && !shiftsLoading && !shiftsError && shifts.length === 0 && (
                <p>Brak dyżurów w wybranym dniu.</p>
            )}
            {shifts.length > 0 && (
                <label>
                    Dyżur
                    <select
                        value={shiftId ?? ""}
                        disabled={hasPendingSave || saving}
                        onChange={(event) => {
                            const value = event.currentTarget.value;
                            setShiftId(value === "" ? null : Number(value));
                            setOrderRowIds([1]);
                            setCrewRowIds([]);
                        }}
                    >
                        <option value="">Wybierz dyżur</option>
                        {shifts.map((shift) => {
                            const ambulance = ambulances.find(
                                ({ id }) => id === shift.ambulanceId
                            );
                            const driver = drivers.find(({ id }) => id === shift.driverId);
                            const registration =
                                ambulance?.registrationPlates ?? `Karetka #${shift.ambulanceId}`;
                            const driverName = driver
                                ? `${driver.firstName} ${driver.lastName}`
                                : `Kierowca #${shift.driverId}`;

                            return (
                                <option key={shift.id} value={shift.id}>
                                    {registration} · {driverName} ·{" "}
                                    {formatShiftTime.format(new Date(shift.startTime))} –{" "}
                                    {formatShiftTime.format(new Date(shift.endTime))}
                                </option>
                            );
                        })}
                    </select>
                </label>
            )}
            {shiftId !== null && (
                <form key={shiftId} onSubmit={handleSubmit}>
                    <fieldset className="historical-save-fields" disabled={hasPendingSave || saving}>
                        <fieldset>
                            <legend>Dane wyjazdu</legend>

                            <label>
                                Adres początkowy
                                <input
                                    name="startAddress"
                                    defaultValue={"Szpital Wołomin"}
                                    maxLength={255}
                                    required />
                            </label>

                            <label>
                                Adres końcowy
                                <input name="actualDestinationAddress" maxLength={255} required />
                            </label>

                            <label>
                                Data i godzina wyjazdu
                                <input
                                    name="startedAt"
                                    type="datetime-local"
                                    min={`${shiftDate}T00:00`}
                                    max={`${shiftDate}T23:59`}
                                    required
                                />
                            </label>

                            <label>
                                Data i godzina powrotu
                                <input name="finishedAt" type="datetime-local" required />
                            </label>

                            <label>
                                Licznik przy wyjeździe (km)
                                <input name="startOdometerKm" type="number" min={0} step={1} required />
                            </label>

                            <label>
                                Licznik przy powrocie (km)
                                <input name="finishOdometerKm" type="number" min={0} step={1} required />
                            </label>
                        </fieldset>
                        <section aria-labelledby="historical-crew-heading">
                            <h2 id="historical-crew-heading">Dodatkowa załoga</h2>

                            {crewRowIds.map((rowId) => (
                                <HistoricalCrewFields
                                    key={rowId}
                                    rowId={rowId}
                                    users={crewCandidates}
                                    onRemove={() =>
                                        setCrewRowIds((current) => current.filter((id) => id !== rowId))
                                    }
                                />
                            ))}

                            <button
                                type="button"
                                onClick={() => {
                                    const rowId = nextCrewRowId.current++;
                                    setCrewRowIds((current) => [...current, rowId]);
                                }}
                            >
                                Dodaj członka załogi
                            </button>
                        </section>

                        {orderRowIds.map((rowId) => (
                            <div key={rowId}>
                                <HistoricalOrderFields
                                    rowId={rowId}
                                    availableOrders={availableOrders}
                                />

                                {orderRowIds.length > 1 && (
                                    <button
                                        type="button"
                                        onClick={() =>
                                            setOrderRowIds((current) => current.filter((id) => id !== rowId))
                                        }
                                    >
                                        Usuń zlecenie
                                    </button>
                                )}
                            </div>
                        ))}

                        <button
                            type="button"
                            onClick={() => {
                                const rowId = nextOrderRowId.current++;
                                setOrderRowIds((current) => [...current, rowId]);
                            }}
                        >
                            Dodaj kolejne zlecenie
                        </button>
                    </fieldset>
                    {saveError && <p role="alert">{saveError}</p>}

                    {hasSubmissionConflict ? (
                        <button
                            key="restart-save"
                            type="button"
                            onClick={(event) => {
                                event.preventDefault();
                                
                                pendingRequest.current = null;
                                setHasPendingSave(false);
                                setHasSubmissionConflict(false);
                                setSaveError("");

                                setShiftId(null);
                                setOrderRowIds([1]);
                                setCrewRowIds([]);
                            }}
                        >Rozpocznij nowy zapis
                        </button>
                    ) : (
                        <button
                            key="submit-save"
                            type="submit"
                            disabled={saving}
                        >
                            {saving
                                ? "Zapisywanie…"
                                : hasPendingSave
                                    ? "Ponów poprzedni zapis"
                                    : "Zapisz wyjazd"}
                        </button>

                    )}
                </form>
            )}
            {saveMessage && <p role="status">{saveMessage}</p>}
        </main>
    );
}
