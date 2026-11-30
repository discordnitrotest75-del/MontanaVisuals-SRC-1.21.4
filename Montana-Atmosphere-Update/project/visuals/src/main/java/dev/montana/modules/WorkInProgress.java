package dev.montana.modules;
import dev.montana.core.Category;
import dev.montana.core.Module;
/** Отдельная карточка, которую нельзя ошибочно включить как готовый модуль. */
public final class WorkInProgress extends Module {
 public WorkInProgress(String name,Category category){super(name,"В разработке",category,"construction");}
 @Override public void setEnabled(boolean value){}
 @Override public void setEnabledSilent(boolean value){}
}
