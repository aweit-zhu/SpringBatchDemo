package com.example.util;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

import org.springframework.core.io.InputStreamResource;
import org.springframework.core.io.Resource;

import com.jcraft.jsch.ChannelSftp;
import com.jcraft.jsch.JSch;
import com.jcraft.jsch.JSchException;
import com.jcraft.jsch.Session;
import com.jcraft.jsch.SftpException;

public class SftpUtil {
	
	private final String host;
	private final int port;
	private final String username;
	private final String password;

	public SftpUtil(String host, int port, String username, String password) {
		this.host = host;
		this.port = port;
		this.username = username;
		this.password = password;
	}

	public void uploadFile(String localFilePath, String remoteFilePath) throws JSchException, SftpException {
		JSch jsch = new JSch();
		Session session = jsch.getSession(username, host, port);
		session.setPassword(password);
		session.setConfig("StrictHostKeyChecking", "no");
		session.connect();

		ChannelSftp channel = (ChannelSftp) session.openChannel("sftp");
		channel.connect();

		channel.put(localFilePath, remoteFilePath);

		channel.disconnect();
		session.disconnect();
	}

	public void downloadFile(String remoteFilePath, String localFilePath) throws JSchException, SftpException {
		JSch jsch = new JSch();
		Session session = jsch.getSession(username, host, port);
		session.setPassword(password);
		session.setConfig("StrictHostKeyChecking", "no");
		session.connect();

		ChannelSftp channel = (ChannelSftp) session.openChannel("sftp");
		channel.connect();

		channel.get(remoteFilePath, localFilePath);

		channel.disconnect();
		session.disconnect();
	}
	
    public static Resource[] getResources(ChannelSftp channelSftp, String remoteFolderPath) throws IOException {
        List<Resource> resourceList = new ArrayList<>();
        try {
            channelSftp.cd(remoteFolderPath);
            @SuppressWarnings("unchecked")
            List<ChannelSftp.LsEntry> lsEntries = channelSftp.ls(".");
            for (ChannelSftp.LsEntry entry : lsEntries) {
                if (!entry.getAttrs().isDir()) {
                    InputStream inputStream = channelSftp.get(entry.getFilename());
                    Resource resource = new InputStreamResource(inputStream);
                    resourceList.add(resource);
                }
            }
        } catch (SftpException e) {
            throw new IOException("Failed to retrieve resources from the SFTP server", e);
        }
        return resourceList.toArray(new Resource[0]);
    }

	public static void main(String[] args) throws IOException, JSchException, SftpException {
		String host = "172.22.103.117";
		int port = 2222;
		String username = "user";
		String password = "password";

		SftpUtil sftpUtil = new SftpUtil(host, port, username, password);
	}
}
