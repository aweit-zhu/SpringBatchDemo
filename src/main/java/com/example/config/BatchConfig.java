package com.example.config;

import java.io.IOException;

import javax.sql.DataSource;

import org.springframework.batch.core.Job;
import org.springframework.batch.core.Step;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.launch.support.RunIdIncrementer;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.item.ItemProcessor;
import org.springframework.batch.item.ItemReader;
import org.springframework.batch.item.ItemWriter;
import org.springframework.batch.item.data.RepositoryItemWriter;
import org.springframework.batch.item.file.FlatFileItemReader;
import org.springframework.batch.item.file.MultiResourceItemReader;
import org.springframework.batch.item.file.mapping.BeanWrapperFieldSetMapper;
import org.springframework.batch.item.file.mapping.DefaultLineMapper;
import org.springframework.batch.item.file.transform.DelimitedLineTokenizer;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;
import org.springframework.transaction.PlatformTransactionManager;

import com.example.listener.MyJobCompletionListener;
import com.example.model.Person;
import com.example.resposity.PersonRepository;
import com.example.util.SftpUtil;
import com.jcraft.jsch.ChannelSftp;
import com.jcraft.jsch.JSchException;
import com.jcraft.jsch.SftpException;

@Configuration
public class BatchConfig {

	@Autowired
	PersonRepository personRepository;

    @Autowired
    MyJobCompletionListener jobCompletionListener;
	
	@Autowired
	ChannelSftp channelSftp;

	@Bean
	public ItemReader<Person> csvReader() throws JSchException, IOException, SftpException{

		Resource[] resources = SftpUtil.getResources(channelSftp, "/upload");

		FlatFileItemReader<Person> fReader = new FlatFileItemReader<>();
		fReader.setLinesToSkip(1);
		fReader.setLineMapper(new DefaultLineMapper<Person>() {
			{
				setLineTokenizer(new DelimitedLineTokenizer() {
					{
						setNames("name", "email");
					}
				});
				setFieldSetMapper(new BeanWrapperFieldSetMapper<Person>() {
					{
						setTargetType(Person.class);
					}
				});
			}
		});

		MultiResourceItemReader<Person> reader = new MultiResourceItemReader<>();
		reader.setResources(resources);
		reader.setDelegate(fReader);

		return reader;
	}
	
//	@Bean
//	public ItemReader<Person> csvReader() {
//		FlatFileItemReader<Person> reader = new FlatFileItemReader<>();
//		reader.setResource(new ClassPathResource("data.csv"));
//		reader.setLinesToSkip(1);
//		reader.setLineMapper(new DefaultLineMapper<Person>() {
//			{
//				setLineTokenizer(new DelimitedLineTokenizer() {
//					{
//						setNames("name", "email");
//					}
//				});
//				setFieldSetMapper(new BeanWrapperFieldSetMapper<Person>() {
//					{
//						setTargetType(Person.class);
//					}
//				});
//			}
//		});
//		return reader;
//	}

	@Bean
	public ItemProcessor<Person, Person> personProcessor() {
		return person -> {
			person.setName(person.getName().toUpperCase());
			return person;
		};
	}

	@Bean
	public ItemWriter<Person> dbWriter(DataSource dataSource) throws JSchException {
		RepositoryItemWriter<Person> writer = new RepositoryItemWriter<>();
		writer.setRepository(personRepository);
		writer.setMethodName("save");
		return writer;
	}

	@Bean
	public Step step(ItemReader<Person> reader, ItemProcessor<Person, Person> processor, ItemWriter<Person> writer,
			JobRepository jobRepository, PlatformTransactionManager transactionManager) {
		return new StepBuilder("myStep", jobRepository).<Person, Person>chunk(10, transactionManager).reader(reader)
				.processor(processor).writer(writer).build();
	}

	@Bean
	public Job job(Step step, JobRepository jobRepository) {
		return new JobBuilder("myJob", jobRepository)
				.listener(jobCompletionListener)
				.incrementer(new RunIdIncrementer())
				.flow(step)
				.end()
				.build();
	}

}