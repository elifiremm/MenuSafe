package com.menusafe.menusafe.integration;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.fail;

class DeploymentGateIT {
    @Test
    void intentionalFailureForDeploymentBlockingVerification() {
        fail("Yalnızca CI/CD negatif senaryo doğrulaması için geçici, kasıtlı hata. Render CD atlanmalıdır.");
    }
}
