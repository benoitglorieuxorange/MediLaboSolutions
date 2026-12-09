package com.bgl.medilabosolutions.backcase.services;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import com.bgl.medilabosolutions.backcase.controller.CaseController;
import com.bgl.medilabosolutions.backcase.controller.ProcessController;
import com.bgl.medilabosolutions.backcase.mappers.CaseMapper;
import com.bgl.medilabosolutions.backcase.repositories.CaseRepository;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

class ServiceWiringTests {

    @Test
    void controllersReceiveServiceImplementationsThroughInterfaces() {
        new ApplicationContextRunner()
                .withUserConfiguration(CaseServiceImpl.class, ProcessServiceImpl.class,
                        CaseController.class, ProcessController.class)
                .withBean(CaseRepository.class, () -> mock(CaseRepository.class))
                .withBean(CaseMapper.class, CaseMapper::new)
                .run(context -> {
                    assertThat(context).hasSingleBean(CaseService.class);
                    assertThat(context).hasSingleBean(ProcessService.class);
                    assertThat(context).hasSingleBean(CaseController.class);
                    assertThat(context).hasSingleBean(ProcessController.class);
                    assertThat(context.getBean(CaseService.class)).isInstanceOf(CaseServiceImpl.class);
                    assertThat(context.getBean(ProcessService.class)).isInstanceOf(ProcessServiceImpl.class);
                });
    }
}
