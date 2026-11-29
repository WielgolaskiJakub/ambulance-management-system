import { useEffect, useState } from "react";
import {
    getDriversForRecovery,
    type RecoveryDriverOption,
    openShiftAfterOutage,
} from "../../api/recoveryApi";
import type { ShiftType } from "../../types/shift";

function getShiftTimes(
    shiftType: ShiftType | "",
    shiftDate: string,
    customStart: string,
    customEnd: string
): { startTime: string; endTime: string } | null {
    if (shiftType === "OTHER") {
        if (!customStart || !customEnd) return null;
        return { startTime: customStart, endTime: customEnd };
    }

    if (!shiftType || !shiftDate) return null;

    if (shiftType === "DAY_12H") {
        return {
            startTime: `${shiftDate}T07:00`,
            endTime: `${shiftDate}T19:00`,
        };
    }

    const nextDay = new Date(`${shiftDate}T00:00:00Z`);
    nextDay.setUTCDate(nextDay.getUTCDate() + 1);
    const nextDate = nextDay.toISOString().slice(0, 10);

    return {
        startTime: `${shiftDate}T${shiftType === "NIGHT_12H" ? "19:00" : "07:00"}`,
        endTime: `${nextDate}T07:00`,
    };
}

type Props = {
    ambulanceId: number;
    onOpened: () => void;
};


export function OpenShiftAfterOutageForm({ ambulanceId, onOpened }: Props) {
    const [drivers, setDrivers] = useState<RecoveryDriverOption[]>([]);
    const [driverId, setDriverId] = useState("");
    const [shiftType, setShiftType] = useState<ShiftType | "">("");
    const [shiftDate, setShiftDate] = useState("");
    const [customStart, setCustomStart] = useState("");
    const [customEnd, setCustomEnd] = useState("");
    const [isOpening, setIsOpening] = useState(false);
    const [openError, setOpenError] = useState("");
    const [loading, setLoading] = useState(true);
    const [errorMessage, setErrorMessage] = useState("");

    useEffect(() => {
        let active = true;

        async function loadDrivers() {
            try {
                const data = await getDriversForRecovery();
                if (active) setDrivers(data);
            } catch {
                if (active) setErrorMessage("Nie udało się pobrać listy kierowców.");
            } finally {
                if (active) setLoading(false);
            }
        }

        void loadDrivers();
        return () => {
            active = false;
        };
    }, []);

    if (loading) return <p>Ładowanie kierowców...</p>;
    if (errorMessage) return <p role="alert">{errorMessage}</p>;
    if (drivers.length === 0) return <p>Brak aktywnych kierowców.</p>;

    const shiftTimes = getShiftTimes(shiftType, shiftDate, customStart, customEnd);

    async function handleOpenShift() {
        if (isOpening || !driverId || !shiftType || !shiftTimes) return;

        const start = new Date(shiftTimes.startTime).getTime();
        const end = new Date(shiftTimes.endTime).getTime();
        const now = Date.now();

        if (!(start <= now && now < end)) {
            setOpenError("Wybierz dyżur, który się już rozpoczął i nadal trwa.");
            return;
        }

        setOpenError("");
        setIsOpening(true);

        try {
            await openShiftAfterOutage({
                ambulanceId,
                driverId: Number(driverId),
                shiftType,
                startTime: shiftTimes.startTime,
                endTime: shiftTimes.endTime,
                defaultMember: null,
            });
        } catch {
            setOpenError("Nie udało się otworzyć dyżuru. Sprawdź dostępność kierowcy i karetki.");
            setIsOpening(false);
            return;
        }
        onOpened();
    }

    return (

        <fieldset className="recovery-shift-fields" disabled={isOpening}>
            <legend>Otwórz dyżur po awarii</legend>
            <label>
                Kierowca pełniący dyżur
                <select
                    required
                    value={driverId}
                    onChange={(event) => {
                        setDriverId(event.currentTarget.value);
                        setShiftType("");
                        setShiftDate("");
                        setCustomStart("");
                        setCustomEnd("");
                        setOpenError("");
                    }}
                >
                    <option value="">Wybierz kierowcę</option>
                    {drivers.map((driver) => (
                        <option key={driver.id} value={driver.id}>
                            {driver.firstName} {driver.lastName}
                        </option>
                    ))}
                </select>
            </label>

            {driverId !== "" && (
                <label>
                    Jaki dyżur pełni załoga?
                    <select
                        required
                        value={shiftType}
                        onChange={(event) => {
                            const value = event.currentTarget.value;

                            if (
                                value === "" ||
                                value === "DAY_12H" ||
                                value === "NIGHT_12H" ||
                                value === "FULL_24H" ||
                                value === "OTHER"
                            ) {
                                setShiftType(value);
                                setShiftDate("");
                                setCustomStart("");
                                setCustomEnd("");
                                setOpenError("");
                            }
                        }}
                    >
                        <option value="">Wybierz typ dyżuru</option>
                        <option value="DAY_12H">Dzienny · 07:00–19:00</option>
                        <option value="NIGHT_12H">Nocny · 19:00–07:00</option>
                        <option value="FULL_24H">Całodobowy · 07:00–07:00</option>
                        <option value="OTHER">Inne godziny</option>
                    </select>
                </label>
            )}

            {shiftType !== "" && shiftType !== "OTHER" && (
                <label>
                    Data rozpoczęcia dyżuru
                    <input
                        type="date"
                        required
                        value={shiftDate}
                        onChange={(event) => setShiftDate(event.currentTarget.value)}
                    />
                </label>
            )}

            {shiftType === "OTHER" && (
                <>
                    <label>
                        Początek dyżuru
                        <input
                            type="datetime-local"
                            required
                            value={customStart}
                            onChange={(event) => setCustomStart(event.currentTarget.value)}
                        />
                    </label>
                    <label>
                        Koniec dyżuru
                        <input
                            type="datetime-local"
                            required
                            min={customStart || undefined}
                            value={customEnd}
                            onChange={(event) => setCustomEnd(event.currentTarget.value)}
                        />
                    </label>
                </>
            )}
            {shiftTimes && (
                <p>
                    Termin dyżuru:{" "}
                    {new Date(shiftTimes.startTime).toLocaleString("pl-PL", {
                        dateStyle: "short",
                        timeStyle: "short",
                    })}
                    {" – "}
                    {new Date(shiftTimes.endTime).toLocaleString("pl-PL", {
                        dateStyle: "short",
                        timeStyle: "short",
                    })}
                </p>
            )}

            {shiftTimes && (
                <button
                    type="button"
                    onClick={handleOpenShift}
                >
                    {isOpening ? "Otwieranie..." : "Otwórz dyżur"}
                </button>
            )}

            {openError && <p role="alert">{openError}</p>}
        </fieldset>
    )
}
