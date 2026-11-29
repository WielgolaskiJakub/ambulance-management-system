import { useEffect, useState, type ReactNode } from "react";
import {
     getActiveShiftForAmbulance,
     finishShiftAfterOutage
     } from "../../api/recoveryApi";
import type { RecoveryShiftSummaryResponse } from "../../types/shift";
import {OpenShiftAfterOutageForm} from "./OpenShiftAfterOutageForm";
import "./RecoveryActiveShiftInfo.css";

type Props = {
    ambulanceId: number;
    children: ReactNode;
}

const dateTimeFormat = new Intl.DateTimeFormat("pl-PL", {
    dateStyle: "short",
    timeStyle: "short",
});


export function RecoveryActiveShiftInfo({ambulanceId, children}: Props){
    const [shift, setShift] = useState<RecoveryShiftSummaryResponse | null>(null);
    const [loading, setLoading] = useState(true);
    const [errorMessage, setErrorMessage] = useState("");
    const [crewContinue, setCrewContinue] = useState<boolean| null>(null);
    const [isFinishing, setIsFinishing] = useState(false);
    const [finishError, setFinishError]= useState("");


    useEffect(() => {
        let active = true;


        async function loadShift(){
            try{
                const data = await getActiveShiftForAmbulance(ambulanceId);
                if(active) setShift(data);
            }catch{
                if(active) setErrorMessage("Nie udało się pobrać dyżuru dla karetki.");
            } finally {
                if(active) setLoading(false);
            }
        }

        void loadShift();
        return () => {
            active = false;
        };
    },[ambulanceId])

    async function handleFinishShift(){
        if(!shift || crewContinue !== false || isFinishing) return;

        setFinishError("");
        setIsFinishing(true);

        try{
            await finishShiftAfterOutage(shift.shiftId);
            setShift(null);
            setCrewContinue(null);
        }catch{
            setFinishError("Nie udało się zakończyć dyżuru. Sprawdź czy wszystkie trasy są rozliczone.");
        }finally{
            setIsFinishing(false);
        }
    }

    if(loading) return <p>Sprawdzanie dyżuru...</p>
    if(errorMessage)return <p role="alert">{errorMessage}</p>
    if(!shift) {
        return (
            <>
        <p>Ta karetka nie ma aktywnego dyżuru.</p>
        <OpenShiftAfterOutageForm
        ambulanceId={ambulanceId}
        onOpened={async () => {
            setLoading(true);

            try{
                const activeShift = await getActiveShiftForAmbulance(ambulanceId);
                setShift(activeShift);
                setCrewContinue(null);
            }catch{
                setErrorMessage("Dyżur został otwarty, ale nie udało się odświeżyć jego danych.")
            }finally{
                setLoading(false);
            }
        }}
        />
        </>
        )
    }

    return(
        <section className="active-shift">
            <div className="active-shift__card">
                <h3>Aktywny dyżur</h3>
                <dl>
                    <div><dt>Kierowca</dt><dd>{shift.driverFullName}</dd></div>
                    <div><dt>Początek</dt><dd><time dateTime={shift.startTime}>{dateTimeFormat.format(new Date(shift.startTime))}</time></dd></div>
                    <div><dt>Koniec</dt><dd><time dateTime={shift.endTime}>{dateTimeFormat.format(new Date(shift.endTime))}</time></dd></div>
                </dl>
            </div>

            <fieldset className="recovery-shift-fields" disabled={isFinishing}>
                <legend>Czy ta załoga nadal pełni dyżur?</legend>

                <label className="recovery-crew-choice">
                    <input
                    type="radio"
                    name={`crew-continues-${shift.shiftId}`}
                    checked={crewContinue === true}
                    onChange={() => setCrewContinue(true)}
                    />
                    Tak, załoga nadal pracuje.
                </label>

                <label className="recovery-crew-choice">
                    <input
                    type="radio"
                    name={`crew-continues-${shift.shiftId}`}
                    checked={crewContinue === false}
                    onChange={() => setCrewContinue(false)}
                    />
                    Nie, załoga zakończyła dyżur.
                </label>

                {crewContinue === false && (
                    <>
                    <button className="recovery-shift-finish" type="button"
                    onClick={handleFinishShift}>
                        {isFinishing ? "Zamykanie..." : "Zakończ dyżur."}
                    </button>
                    {finishError && <p role="alert">{finishError}</p>}
                    </>
                )}
            </fieldset>
            {crewContinue === true && children}
        </section>
    );
}
