package dev.freevisuals.client.presence;

import com.sun.jna.platform.win32.Kernel32;
import com.sun.jna.platform.win32.WinBase;
import com.sun.jna.platform.win32.WinNT;
import com.sun.jna.ptr.IntByReference;
import java.io.*;
import java.util.Arrays;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;

/** A waiting synchronous pipe read can block writes on Windows. Only read bytes already available. */
final class WindowsDiscordPipe implements DiscordPresence.Transport {
    private final WinNT.HANDLE handle;
    private final AtomicBoolean closed=new AtomicBoolean();
    private WindowsDiscordPipe(WinNT.HANDLE handle){this.handle=handle;}
    static WindowsDiscordPipe open(String path)throws IOException{
        var handle=Kernel32.INSTANCE.CreateFile(path,WinNT.GENERIC_READ|WinNT.GENERIC_WRITE,0,null,WinNT.OPEN_EXISTING,0,null);
        if(handle==null||WinBase.INVALID_HANDLE_VALUE.equals(handle))throw new IOException("Discord pipe open failed: "+Kernel32.INSTANCE.GetLastError());
        return new WindowsDiscordPipe(handle);
    }
    private IOException failure(String action){return new IOException("Discord pipe "+action+" failed: "+Kernel32.INSTANCE.GetLastError());}
    private final InputStream input=new InputStream(){
        @Override public int read()throws IOException{byte[] b=new byte[1];int count=read(b,0,1);return count<0?-1:b[0]&255;}
        @Override public int read(byte[] bytes,int offset,int length)throws IOException{
            Objects.checkFromIndexSize(offset,length,bytes.length);if(length==0)return 0;
            var available=new IntByReference();
            while(!closed.get()){
                if(!Kernel32.INSTANCE.PeekNamedPipe(handle,null,0,null,available,null))throw failure("peek");
                int amount=Math.min(length,available.getValue());
                if(amount>0){byte[] buffer=new byte[amount];var read=new IntByReference();if(!Kernel32.INSTANCE.ReadFile(handle,buffer,amount,read,null))throw failure("read");int count=read.getValue();if(count==0)throw new EOFException("Discord pipe closed");System.arraycopy(buffer,0,bytes,offset,count);return count;}
                try{Thread.sleep(5);}catch(InterruptedException e){Thread.currentThread().interrupt();throw new InterruptedIOException("Discord pipe read cancelled");}
            }
            throw new EOFException("Discord pipe closed");
        }
    };
    private final OutputStream output=new OutputStream(){
        @Override public void write(int value)throws IOException{write(new byte[]{(byte)value});}
        @Override public void write(byte[] bytes,int offset,int length)throws IOException{
            Objects.checkFromIndexSize(offset,length,bytes.length);int position=offset,end=offset+length;
            while(position<end){if(closed.get())throw new EOFException("Discord pipe closed");byte[] buffer=Arrays.copyOfRange(bytes,position,end);var written=new IntByReference();if(!Kernel32.INSTANCE.WriteFile(handle,buffer,buffer.length,written,null))throw failure("write");if(written.getValue()==0)throw new EOFException("Discord pipe closed");position+=written.getValue();}
        }
    };
    public InputStream input(){return input;}
    public OutputStream output(){return output;}
    @Override public void close(){if(closed.compareAndSet(false,true))Kernel32.INSTANCE.CloseHandle(handle);}
}
