package com.example.listener;

import org.springframework.batch.core.BatchStatus;
import org.springframework.batch.core.JobExecution;
import org.springframework.batch.core.JobExecutionListener;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.jcraft.jsch.ChannelSftp;

@Component
public class MyJobCompletionListener implements JobExecutionListener {

	@Autowired
	ChannelSftp channelSftp;

	@Override
	public void beforeJob(JobExecution jobExecution) {

	}

	@Override
	public void afterJob(JobExecution jobExecution) {

        if (jobExecution.getStatus() == BatchStatus.COMPLETED) {

        } else if (jobExecution.getStatus() == BatchStatus.FAILED) {
            
        }
	}
}