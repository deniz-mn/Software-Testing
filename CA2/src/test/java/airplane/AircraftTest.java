package airplane;

import airplane.components.Engine;
import airplane.components.FuelSystem;
import airplane.components.LandingGear;
import airplane.components.NavigationSystem;
import airplane.exceptions.FlightException;
import airplane.models.FlightStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InOrder;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class AircraftTest {
    private Engine engine;
    private FuelSystem fuelSystem;
    private LandingGear landingGear;
    private NavigationSystem navigationSystem;
    private Aircraft aircraft;

    @BeforeEach
    void setUp() {
        engine = mock(Engine.class);
        fuelSystem = mock(FuelSystem.class);
        landingGear = mock(LandingGear.class);
        navigationSystem = mock(NavigationSystem.class);

        aircraft = new Aircraft(engine, fuelSystem, landingGear, navigationSystem);
    }

    private void prepareSuccessfully() {
        when(engine.isOperational()).thenReturn(true);
        when(fuelSystem.hasEnoughFuel()).thenReturn(true);
        when(navigationSystem.isRouteAvailable()).thenReturn(true);
        aircraft.prepareForTakeoff();
    }

    private void startFlight() {
        prepareSuccessfully();
        aircraft.takeOff();
    }

    @Test
    void newAircraftIsGroundedWithoutCallingCollaborators() {
        assertEquals(FlightStatus.GROUNDED, aircraft.getStatus());
        verifyNoInteractions(engine, fuelSystem, landingGear, navigationSystem);
    }

    @Test
    void preparationChecksEveryPrerequisiteAndMakesAircraftReady() {
        prepareSuccessfully();

        assertEquals(FlightStatus.READY, aircraft.getStatus());
        verify(engine, times(1)).isOperational();
        verify(fuelSystem, times(1)).hasEnoughFuel();
        verify(navigationSystem, times(1)).isRouteAvailable();
        verifyNoInteractions(landingGear);
        verify(engine, never()).start();
    }

    @Test
    void preparationRejectsBrokenEngineBeforeCheckingFuelOrRoute() {
        when(engine.isOperational()).thenReturn(false);

        assertThrows(FlightException.class, aircraft::prepareForTakeoff);

        assertEquals(FlightStatus.GROUNDED, aircraft.getStatus());
        verify(engine, times(1)).isOperational();
        verify(engine, never()).start();
        verifyNoInteractions(fuelSystem, navigationSystem, landingGear);
    }

    @Test
    void preparationRejectsInsufficientFuelBeforeCheckingRoute() {
        when(engine.isOperational()).thenReturn(true);
        when(fuelSystem.hasEnoughFuel()).thenReturn(false);

        assertThrows(FlightException.class, aircraft::prepareForTakeoff);

        assertEquals(FlightStatus.GROUNDED, aircraft.getStatus());
        verify(engine, times(1)).isOperational();
        verify(fuelSystem, times(1)).hasEnoughFuel();
        verify(engine, never()).start();
        verifyNoInteractions(navigationSystem, landingGear);
    }

    @Test
    void preparationRejectsUnavailableRoute() {
        when(engine.isOperational()).thenReturn(true);
        when(fuelSystem.hasEnoughFuel()).thenReturn(true);
        when(navigationSystem.isRouteAvailable()).thenReturn(false);

        assertThrows(FlightException.class, aircraft::prepareForTakeoff);

        assertEquals(FlightStatus.GROUNDED, aircraft.getStatus());
        verify(navigationSystem, times(1)).isRouteAvailable();
        verify(engine, never()).start();
        verifyNoInteractions(landingGear);
    }

    @Test
    void preparationPropagatesSensorFailureAndDoesNotBecomeReady() {
        IllegalStateException sensorFailure = new IllegalStateException("Sensor failed");

        when(engine.isOperational()).thenThrow(sensorFailure);

        IllegalStateException thrown = assertThrows(
                IllegalStateException.class, aircraft::prepareForTakeoff);

        assertSame(sensorFailure, thrown);
        assertEquals(FlightStatus.GROUNDED, aircraft.getStatus());
        verify(engine, times(1)).isOperational();
        verify(engine, never()).start();
        verifyNoInteractions(fuelSystem, navigationSystem, landingGear);
    }

    @Test
    void takeoffStartsEngineBeforeRetractingGearAndEntersFlight() {
        prepareSuccessfully();

        doNothing().when(engine).start();
        doNothing().when(landingGear).retract();

        aircraft.takeOff();

        assertEquals(FlightStatus.IN_FLIGHT, aircraft.getStatus());
        InOrder order = inOrder(engine, landingGear);
        order.verify(engine).start();
        order.verify(landingGear).retract();
        verify(engine, times(1)).start();
        verify(landingGear, times(1)).retract();
        verify(landingGear, never()).deploy();
    }

    @Test
    void takeoffWithoutPreparationFailsWithoutStartingEngine() {
        assertThrows(FlightException.class, aircraft::takeOff);

        assertEquals(FlightStatus.GROUNDED, aircraft.getStatus());
        verifyNoInteractions(engine, fuelSystem, landingGear, navigationSystem);
    }

    @Test
    void engineStartFailureAbortsTakeoffAndPreservesCause() {
        prepareSuccessfully();
        IllegalStateException failure = new IllegalStateException("Start failed");
        doThrow(failure).when(engine).start();

        FlightException thrown = assertThrows(FlightException.class, aircraft::takeOff);

        assertSame(failure, thrown.getCause());
        assertEquals(FlightStatus.ABORTED, aircraft.getStatus());
        verify(engine, times(1)).start();
        verifyNoInteractions(landingGear);
    }

    @Test
    void gearRetractionFailureAbortsTakeoffAndPreservesCause() {
        prepareSuccessfully();
        IllegalStateException failure = new IllegalStateException("Gear jammed");
        doThrow(failure).when(landingGear).retract();

        FlightException thrown = assertThrows(FlightException.class, aircraft::takeOff);

        assertSame(failure, thrown.getCause());
        assertEquals(FlightStatus.ABORTED, aircraft.getStatus());
        InOrder order = inOrder(engine, landingGear);
        order.verify(engine).start();
        order.verify(landingGear).retract();
    }

    @Test
    void cruiseConsumesTheRequestedFuelAndStaysInFlight() {
        startFlight();

        aircraft.cruise(25.0);

        assertEquals(FlightStatus.IN_FLIGHT, aircraft.getStatus());
        verify(fuelSystem, times(1)).consumeFuel(25.0);
        verify(engine, times(2)).isOperational();
        verify(engine, never()).stop();
        verify(landingGear, never()).deploy();
    }

    @Test
    void engineFailureDuringCruiseTriggersEmergencyLandingWithoutUsingFuel() {

        when(engine.isOperational()).thenReturn(true, false);
        when(fuelSystem.hasEnoughFuel()).thenReturn(true);
        when(navigationSystem.isRouteAvailable()).thenReturn(true);
        aircraft.prepareForTakeoff();
        aircraft.takeOff();

        assertDoesNotThrow(() -> aircraft.cruise(25.0));

        assertEquals(FlightStatus.LANDED, aircraft.getStatus());
        verify(engine, times(2)).isOperational();

        verify(fuelSystem, never()).consumeFuel(any(Double.class));
        InOrder order = inOrder(landingGear, engine);
        order.verify(landingGear).deploy();
        order.verify(engine).stop();
        verify(landingGear, times(1)).deploy();
        verify(engine, times(1)).stop();
    }

    @Test
    void fuelConsumptionFailureLandsAircraftAndWrapsOriginalException() {
        startFlight();
        IllegalStateException failure = new IllegalStateException("Fuel pump failed");
        doThrow(failure).when(fuelSystem).consumeFuel(any(Double.class));

        FlightException thrown = assertThrows(
                FlightException.class, () -> aircraft.cruise(25.0));

        assertSame(failure, thrown.getCause());
        assertEquals(FlightStatus.LANDED, aircraft.getStatus());
        InOrder order = inOrder(fuelSystem, landingGear, engine);
        order.verify(fuelSystem).consumeFuel(25.0);
        order.verify(landingGear).deploy();
        order.verify(engine).stop();
        verify(fuelSystem, times(1)).consumeFuel(25.0);
        verify(landingGear, times(1)).deploy();
        verify(engine, times(1)).stop();
    }

    @ParameterizedTest
    @ValueSource(doubles = {0.0, -1.0, -25.0})
    void cruiseRejectsNonPositiveAmountsWithoutConsumingFuel(double amount) {
        startFlight();

        assertThrows(IllegalArgumentException.class, () -> aircraft.cruise(amount));

        assertEquals(FlightStatus.IN_FLIGHT, aircraft.getStatus());
        verify(fuelSystem, never()).consumeFuel(any(Double.class));
        verify(engine, times(1)).isOperational();
        verify(landingGear, never()).deploy();
        verify(engine, never()).stop();
    }

    @Test
    void normalLandingDeploysGearBeforeStoppingEngine() {
        startFlight();

        aircraft.land();

        assertEquals(FlightStatus.LANDED, aircraft.getStatus());
        InOrder order = inOrder(landingGear, engine);
        order.verify(landingGear).deploy();
        order.verify(engine).stop();
        verify(landingGear, times(1)).deploy();
        verify(engine, times(1)).stop();
    }

    @Test
    void explicitEmergencyLandingDeploysGearBeforeStoppingEngine() {
        startFlight();

        aircraft.emergencyLand();

        assertEquals(FlightStatus.LANDED, aircraft.getStatus());
        InOrder order = inOrder(landingGear, engine);
        order.verify(landingGear).deploy();
        order.verify(engine).stop();
        verify(landingGear, times(1)).deploy();
        verify(engine, times(1)).stop();
    }

    @ParameterizedTest
    @ValueSource(strings = {"cruise", "land", "emergencyLand"})
    void flightOperationsAreRejectedWhileGrounded(String operation) {
        assertThrows(FlightException.class, () -> {
            switch (operation) {
                case "cruise" -> aircraft.cruise(10.0);
                case "land" -> aircraft.land();
                case "emergencyLand" -> aircraft.emergencyLand();
                default -> throw new AssertionError("Unknown operation: " + operation);
            }
        });

        assertEquals(FlightStatus.GROUNDED, aircraft.getStatus());
        verifyNoInteractions(engine, fuelSystem, landingGear, navigationSystem);
    }

    @Test
    void preparationDuringFlightIsRejectedBeforeCheckingCollaboratorsAgain() {
        startFlight();

        assertThrows(FlightException.class, aircraft::prepareForTakeoff);

        assertEquals(FlightStatus.IN_FLIGHT, aircraft.getStatus());
        verify(engine, times(1)).isOperational();
        verify(fuelSystem, times(1)).hasEnoughFuel();
        verify(navigationSystem, times(1)).isRouteAvailable();
    }

    @Test
    void landedAircraftCanBePreparedForAnotherFlight() {
        startFlight();
        aircraft.land();

        aircraft.prepareForTakeoff();

        assertEquals(FlightStatus.READY, aircraft.getStatus());
        verify(engine, times(2)).isOperational();
        verify(fuelSystem, times(2)).hasEnoughFuel();
        verify(navigationSystem, times(2)).isRouteAvailable();
    }

    @Test
    void resetRemovesStubbingAndHistoryAndAllowsEngineToBeRestubbed() {
        startFlight();
        aircraft.land();
        verify(engine, times(1)).isOperational();
        verify(engine, times(1)).start();
        verify(engine, times(1)).stop();


        reset(engine);
        verifyNoInteractions(engine);


        assertThrows(FlightException.class, aircraft::prepareForTakeoff);
        assertEquals(FlightStatus.LANDED, aircraft.getStatus());
        verify(engine, times(1)).isOperational();

        when(engine.isOperational()).thenReturn(true);
        aircraft.prepareForTakeoff();

        assertEquals(FlightStatus.READY, aircraft.getStatus());
        verify(engine, times(2)).isOperational();
        verify(engine, never()).start();
        verify(engine, never()).stop();
        verify(fuelSystem, times(2)).hasEnoughFuel();
        verify(navigationSystem, times(2)).isRouteAvailable();
    }
}
