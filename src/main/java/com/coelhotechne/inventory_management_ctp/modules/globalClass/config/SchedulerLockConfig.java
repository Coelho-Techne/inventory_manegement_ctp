package com.coelhotechne.inventory_management_ctp.modules.globalClass.config;

import net.javacrumbs.shedlock.core.LockProvider;
import net.javacrumbs.shedlock.provider.jdbctemplate.JdbcTemplateLockProvider;
import net.javacrumbs.shedlock.spring.annotation.EnableSchedulerLock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;

import javax.sql.DataSource;

//Com varias replicas da API, cada tarefa agendada (@SchedulerLock) roda em uma so: a primeira que grava a trava
//na tabela shedlock executa, as outras pulam aquela rodada. Sem isso o resumo de alertas saia em dobro e
//a Focus NFe e as adquirentes eram consultadas uma vez por instancia.
//- lockAtMostFor: se a instancia cair no meio, a trava expira sozinha depois desse prazo.
//- lockAtLeastFor: segura a trava mesmo se a tarefa terminar antes, para uma instancia com relogio atrasado
//  nao repetir a mesma rodada (app.scheduler.*-lock-at-least; zero nos testes automatizados).
//O horario vem do banco (usingDbTime): relogios diferentes entre servidores nao confundem a trava
@Configuration
@EnableSchedulerLock(defaultLockAtMostFor = "30m")
public class SchedulerLockConfig {
    @Bean
    public LockProvider lockProvider(DataSource dataSource) {
        return new JdbcTemplateLockProvider(JdbcTemplateLockProvider.Configuration.builder()
                .withJdbcTemplate(new JdbcTemplate(dataSource))
                .usingDbTime()
                .build());
    }
}
