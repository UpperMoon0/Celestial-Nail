package com.nstut.celestialnail.client;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.resources.ResourceLocation;
/** Listener-relative cinematic mix: height never makes an overhead rift inaudible. */
final class CelestialNailAtmosphereSound extends AbstractTickableSoundInstance {
    float gain;
    CelestialNailAtmosphereSound(String name,boolean repeat) {
        super(SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("celestial_nail",name)),SoundSource.AMBIENT,SoundInstance.createUnseededRandom());
        looping=repeat; delay=0; relative=true; attenuation=SoundInstance.Attenuation.NONE; volume=0;
    }
    public boolean canStartSilent() {return true;}
    void setGain(float value) {gain=value; volume=Math.max(0,Math.min(1,value));}
    public void tick() {setGain(gain);}
    void finish() {stop();}
}
