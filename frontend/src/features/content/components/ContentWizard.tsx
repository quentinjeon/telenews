'use client';

import { type FC } from 'react';
import { useContentJobStore } from '../stores/contentJobStore';
import { Step1SourceSelect } from './wizard/Step1SourceSelect';
import { Step2OutputConfig } from './wizard/Step2OutputConfig';
import { Step3Result } from './wizard/Step3Result';

const STEPS = [
  { label: '소스 선택' },
  { label: '출력 설정' },
  { label: '결과 확인' },
];

export const ContentWizard: FC = () => {
  const step = useContentJobStore((s) => s.step);

  return (
    <div className="space-y-6">
      {/* 스텝 인디케이터 */}
      <div className="flex items-center gap-0">
        {STEPS.map((s, i) => {
          const stepNum = i + 1;
          const isActive = step === stepNum;
          const isDone = step > stepNum;
          return (
            <div key={stepNum} className="flex items-center">
              <div className="flex items-center gap-2">
                <div
                  className={`w-8 h-8 rounded-full flex items-center justify-center text-sm font-bold transition-colors ${
                    isDone
                      ? 'bg-green-500 text-white'
                      : isActive
                      ? 'bg-primary text-primary-foreground'
                      : 'bg-muted text-muted-foreground'
                  }`}
                >
                  {isDone ? '✓' : stepNum}
                </div>
                <span
                  className={`text-sm font-medium ${
                    isActive ? 'text-foreground' : 'text-muted-foreground'
                  }`}
                >
                  {s.label}
                </span>
              </div>
              {i < STEPS.length - 1 && (
                <div className={`mx-3 h-0.5 w-12 ${isDone ? 'bg-green-500' : 'bg-muted'}`} />
              )}
            </div>
          );
        })}
      </div>

      {/* 스텝별 컨텐츠 */}
      {step === 1 && <Step1SourceSelect />}
      {step === 2 && <Step2OutputConfig />}
      {step === 3 && <Step3Result />}
    </div>
  );
};
